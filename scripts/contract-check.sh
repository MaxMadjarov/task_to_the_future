#!/usr/bin/env bash
#
# Contract check for the Task REST service.
# Runs the reference scenario and the error cases against one running module.
# The instance must be fresh (empty store), e.g. right after "docker compose up".
#
# Usage:   scripts/contract-check.sh <base-url>
# Example: scripts/contract-check.sh http://localhost:8008
#
# Requires bash, curl and jq. JSON responses are parsed with jq and compared by
# field values and types, independent of the order of the fields.

set -u

if [ $# -ne 1 ]; then
    echo "Usage: $0 <base-url>" >&2
    exit 2
fi
for tool in curl jq; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        echo "Required tool '$tool' not found." >&2
        exit 2
    fi
done

API="${1%/}/api/tasks"
UUID_PATTERN='^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
CREATED_AT_PATTERN='^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}\.[0-9]{3}Z$'
UNKNOWN_ID="00000000-0000-0000-0000-000000000000"
EMPTY_STATS='{"total":0,"open":0,"done":0,"overdue":0}'

HEADERS_FILE="$(mktemp)"
trap 'rm -f "$HEADERS_FILE"' EXIT

CHECKS=0
FAILURES=0
STATUS=""
BODY=""

# call METHOD URL [BODY]  -> sets STATUS and BODY (raw response body)
call() {
    local method="$1" url="$2" response
    if [ $# -ge 3 ]; then
        response="$(curl -sS -X "$method" -D "$HEADERS_FILE" -w '\n%{http_code}' \
            -H 'Content-Type: application/json' --data-binary "$3" "$url")"
    else
        response="$(curl -sS -X "$method" -D "$HEADERS_FILE" -w '\n%{http_code}' "$url")"
    fi
    STATUS="${response##*$'\n'}"
    BODY="${response%$'\n'*}"
}

header() {
    grep -i "^$1:" "$HEADERS_FILE" | head -n 1 | cut -d' ' -f2- | tr -d '\r'
}

check() {
    local description="$1"
    shift
    CHECKS=$((CHECKS + 1))
    if "$@"; then
        echo "PASS  $description"
    else
        FAILURES=$((FAILURES + 1))
        echo "FAIL  $description"
        echo "      status: $STATUS"
        echo "      body:   $BODY"
    fi
}

status_is() { [ "$STATUS" = "$1" ]; }

# json FILTER [jq options...] -> true if BODY is valid JSON and FILTER evaluates to true
json() {
    local filter="$1"
    shift
    printf '%s' "$BODY" | jq -e "$@" "$filter" >/dev/null 2>&1
}

# value FILTER -> raw value of FILTER applied to BODY
value() {
    printf '%s' "$BODY" | jq -r "$1" 2>/dev/null
}

# ok STATUS FILTER [jq options...] -> status matches and FILTER is true
ok() {
    local expected="$1"
    shift
    status_is "$expected" && json "$@"
}

# error STATUS -> status matches and body is exactly {"error": "<string>"}
error() {
    ok "$1" '(keys == ["error"]) and (.error | type == "string")'
}

echo "Contract check against $API"
echo

# 1. Empty store
call GET "$API"
check "GET list on empty store returns 200 []" ok 200 '. == []'

# 2. Create
call POST "$API" '{"title":"Compare Java records","dueDate":"2027-01-15"}'
LOCATION="$(header Location)"
ID="$(value .id)"
CREATED_AT="$(value .createdAt)"
check "POST returns 201 with submitted fields and defaults" ok 201 \
    '(keys | length) == 6 and .title == "Compare Java records" and .description == ""
     and .dueDate == "2027-01-15" and .done == false'
check "POST returns a UUID id" json '.id | test($p)' --arg p "$UUID_PATTERN"
check "POST returns createdAt in ISO-8601 UTC with milliseconds" json '.createdAt | test($p)' --arg p "$CREATED_AT_PATTERN"
check "POST sets Location header ending with the id" eval '[ -n "$LOCATION" ] && [ "${LOCATION##*/}" = "$ID" ]'

if [ -z "$LOCATION" ]; then
    echo "No Location header - cannot continue."
    exit 1
fi

# 3. Patch done
call PATCH "$LOCATION" '{"done":true}'
check "PATCH done=true changes only done" ok 200 \
    '.done == true and .dueDate == "2027-01-15" and .title == "Compare Java records" and .description == ""'

# 4. Patch dueDate null
call PATCH "$LOCATION" '{"dueDate":null}'
check "PATCH dueDate=null clears the due date and keeps done" ok 200 '.dueDate == null and .done == true'

call GET "$LOCATION"
check "GET returns the task with stable id and createdAt" ok 200 \
    '.id == $id and .createdAt == $createdAt' --arg id "$ID" --arg createdAt "$CREATED_AT"

# 5. Stats
call GET "$API/stats"
check "GET stats after patches" ok 200 '. == {"total":1,"open":0,"done":1,"overdue":0}'

# 6. Replace
call PUT "$LOCATION" '{"title":"Replaced","description":"All four fields","dueDate":"2027-02-01","done":false}'
check "PUT replaces all writable fields and keeps id and createdAt" ok 200 \
    '.title == "Replaced" and .description == "All four fields" and .dueDate == "2027-02-01" and .done == false
     and .id == $id and .createdAt == $createdAt' --arg id "$ID" --arg createdAt "$CREATED_AT"

# Leap day, sent with a trailing newline (whitespace after the object is valid)
call PATCH "$LOCATION" $'{"dueDate":"2028-02-29"}\n'
check "PATCH leap day with trailing newline is accepted" ok 200 '.dueDate == "2028-02-29"'
BEFORE_ERRORS="$BODY"

# 7. Error cases
call POST "$API" '{"title":" \t "}'
check "POST whitespace-only title returns 400" error 400
call POST "$API" '{"description":"no title"}'
check "POST without title returns 400" error 400
call POST "$API" '{"title":"T","done":"true"}'
check "POST string for done returns 400" error 400
call POST "$API" '{"title":"T","priority":1}'
check "POST unknown field returns 400" error 400
call POST "$API" '{"title":"T","id":"11043171-e938-45ec-8d35-f4ab1bd99530"}'
check "POST client-supplied id returns 400" error 400
call POST "$API" '{"title":"T","createdAt":"2026-12-10T10:00:00.000Z"}'
check "POST client-supplied createdAt returns 400" error 400
call POST "$API" '{"title":'
check "POST malformed JSON returns 400" error 400
call POST "$API" '[]'
check "POST JSON array returns 400" error 400
for date in "15.01.2027" "+10000-01-01" "-0001-01-01" "2027-02-29"; do
    call POST "$API" "{\"title\":\"T\",\"dueDate\":\"$date\"}"
    check "POST dueDate $date returns 400" error 400
done
call PUT "$LOCATION" '{"title":"T","description":"","done":false}'
check "PUT without dueDate key returns 400" error 400
call PATCH "$LOCATION" '{}'
check "PATCH empty object returns 400" error 400
call PATCH "$LOCATION" '{"title":"Changed","done":"true"}'
check "PATCH with one invalid field returns 400" error 400
call PATCH "$LOCATION" '{"done":true}{}'
check "PATCH with two JSON objects returns 400" error 400
call GET "$LOCATION"
check "Failed edits left the task unchanged" ok 200 '. == $before' --argjson before "$BEFORE_ERRORS"
call GET "$API/not-a-uuid"
check "GET malformed UUID returns 400" error 400
call GET "$API/$UNKNOWN_ID"
check "GET unknown UUID returns 404" error 404
call PUT "$API/$UNKNOWN_ID" '{"title":"T","description":"","dueDate":null,"done":false}'
check "PUT unknown UUID returns 404" error 404
call PATCH "$API/$UNKNOWN_ID" '{"done":true}'
check "PATCH unknown UUID returns 404" error 404
call DELETE "$API/$UNKNOWN_ID"
check "DELETE unknown UUID returns 404" error 404

# 8. Delete
call DELETE "$LOCATION"
check "DELETE returns 204 with empty body" eval 'status_is 204 && [ -z "$BODY" ]'
call GET "$LOCATION"
check "GET deleted task returns 404" error 404
call DELETE "$LOCATION"
check "DELETE deleted task returns 404" error 404
call GET "$API/stats"
check "GET stats after delete returns 200 with zeros" ok 200 '. == $empty' --argjson empty "$EMPTY_STATS"
call GET "$API"
check "GET list after delete returns 200 []" ok 200 '. == []'

echo
echo "$((CHECKS - FAILURES))/$CHECKS checks passed."
[ "$FAILURES" -eq 0 ]
