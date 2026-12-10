package eu.thinkstars.tasks.domain;

/**
 * Task counts returned by {@code GET /api/tasks/stats}.
 *
 * <p>[Java 8] Hand-written immutable value class; becomes a record in java-17.
 */
public final class TaskStats {

    private final long total;
    private final long open;
    private final long done;
    private final long overdue;

    public TaskStats(long total, long open, long done, long overdue) {
        this.total = total;
        this.open = open;
        this.done = done;
        this.overdue = overdue;
    }

    public long getTotal() {
        return total;
    }

    public long getOpen() {
        return open;
    }

    public long getDone() {
        return done;
    }

    public long getOverdue() {
        return overdue;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TaskStats)) {
            return false;
        }
        TaskStats that = (TaskStats) other;
        return total == that.total && open == that.open && done == that.done && overdue == that.overdue;
    }

    @Override
    public int hashCode() {
        int result = Long.hashCode(total);
        result = 31 * result + Long.hashCode(open);
        result = 31 * result + Long.hashCode(done);
        result = 31 * result + Long.hashCode(overdue);
        return result;
    }

    @Override
    public String toString() {
        return "TaskStats[total=" + total + ", open=" + open + ", done=" + done + ", overdue=" + overdue + "]";
    }
}
