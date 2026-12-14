package org.personalprojects.jobscheduler.repository;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;

public final class ScheduleDueRunFunction {
    private static final String SCHEDULE_RUN_SQL = loadScheduleRunSql();

    private ScheduleDueRunFunction() {
    }

    // H2 supplies the connection used by the calling transaction.
    public static int scheduleDueRun(Connection connection, int jobId, LocalDateTime observedDueAt,
                                     LocalDateTime nextRun, LocalDateTime writtenAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SCHEDULE_RUN_SQL)) {
            statement.setObject(1, writtenAt);
            statement.setObject(2, writtenAt);
            statement.setObject(3, nextRun);
            statement.setObject(4, writtenAt);
            statement.setInt(5, jobId);
            statement.setObject(6, observedDueAt);
            statement.setObject(7, nextRun);
            return statement.executeUpdate();
        }
    }

    private static String loadScheduleRunSql() {
        String resourcePath = "/plsql/scheudleRun.sql";
        try (InputStream resource = ScheduleDueRunFunction.class.getResourceAsStream(resourcePath)) {
            if (resource == null) {
                throw new IllegalStateException("Missing scheduler SQL resource " + resourcePath);
            }
            return new String(resource.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read scheduler SQL resource " + resourcePath, exception);
        }
    }
}
