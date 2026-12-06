package com.example.tasks;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;

/**
 * API tests over HTTP against a running server.
 * This file is the same in every java-XX folder: the API contract must not change.
 *
 * Run: start the server, then "./mvnw verify -Pit" (base URL: -Dapi.url=...).
 */
class TaskApiIT {

    @BeforeAll
    static void configure() {
        RestAssured.baseURI = System.getProperty("api.url", "http://localhost:8080/tasks/api");
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    private static long createTask(String json) {
        return given().contentType(ContentType.JSON).body(json)
                .when().post("/tasks")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    @Test
    void infoShowsJavaVersion() {
        given().when().get("/info")
                .then().statusCode(200)
                .body("javaVersion", notNullValue());
    }

    @Test
    void createAndGetTask() {
        given().contentType(ContentType.JSON)
                .body("{\"title\":\"Learn lambdas\",\"description\":\"Java 8\",\"dueDate\":\"2030-01-31\"}")
                .when().post("/tasks")
                .then().statusCode(201)
                .header("Location", containsString("/tasks/"))
                .body("id", notNullValue())
                .body("title", equalTo("Learn lambdas"))
                .body("done", equalTo(false))
                .body("dueDate", equalTo("2030-01-31"))
                .body("createdAt", notNullValue());

        long id = createTask("{\"title\":\"Read it back\"}");
        given().when().get("/tasks/" + id)
                .then().statusCode(200)
                .body("title", equalTo("Read it back"));
    }

    @Test
    void createWithoutTitleIsRejected() {
        given().contentType(ContentType.JSON).body("{\"description\":\"no title\"}")
                .when().post("/tasks")
                .then().statusCode(400);
    }

    @Test
    void listAndFilterByDone() {
        long open = createTask("{\"title\":\"Open task\"}");
        long done = createTask("{\"title\":\"Done task\",\"done\":true}");

        given().when().get("/tasks")
                .then().statusCode(200)
                .body("id", hasItem((int) open))
                .body("id", hasItem((int) done));

        given().queryParam("done", true).when().get("/tasks")
                .then().statusCode(200)
                .body("done", everyItem(equalTo(true)))
                .body("id", not(hasItem((int) open)));
    }

    @Test
    void overdueListsOpenTasksPastDueDate() {
        long late = createTask("{\"title\":\"Late\",\"dueDate\":\"2000-01-01\"}");
        long future = createTask("{\"title\":\"Future\",\"dueDate\":\"2999-01-01\"}");

        given().when().get("/tasks/overdue")
                .then().statusCode(200)
                .body("id", hasItem((int) late))
                .body("id", not(hasItem((int) future)));
    }

    @Test
    void updateTask() {
        long id = createTask("{\"title\":\"Before\"}");

        given().contentType(ContentType.JSON)
                .body("{\"title\":\"After\",\"done\":true}")
                .when().put("/tasks/" + id)
                .then().statusCode(200)
                .body("id", equalTo((int) id))
                .body("title", equalTo("After"))
                .body("done", equalTo(true));
    }

    @Test
    void patchChangesOnlyGivenFields() {
        long id = createTask("{\"title\":\"Keep me\",\"description\":\"Keep me too\"}");

        given().contentType(ContentType.JSON)
                .body("{\"done\":true}")
                .when().patch("/tasks/" + id)
                .then().statusCode(200)
                .body("title", equalTo("Keep me"))
                .body("description", equalTo("Keep me too"))
                .body("done", equalTo(true));
    }

    @Test
    void patchWithBlankTitleIsRejected() {
        long id = createTask("{\"title\":\"Valid\"}");

        given().contentType(ContentType.JSON)
                .body("{\"title\":\"  \"}")
                .when().patch("/tasks/" + id)
                .then().statusCode(400);
    }

    @Test
    void deleteTask() {
        long id = createTask("{\"title\":\"Delete me\"}");

        given().when().delete("/tasks/" + id).then().statusCode(204);
        given().when().get("/tasks/" + id).then().statusCode(404);
        given().when().delete("/tasks/" + id).then().statusCode(404);
    }

    @Test
    void unknownTaskIsNotFound() {
        given().when().get("/tasks/999999").then().statusCode(404);
        given().contentType(ContentType.JSON).body("{\"title\":\"x\"}")
                .when().put("/tasks/999999").then().statusCode(404);
        given().contentType(ContentType.JSON).body("{\"done\":true}")
                .when().patch("/tasks/999999").then().statusCode(404);
    }
}
