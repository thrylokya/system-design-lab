package org.personalprojects.executionengine.repository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class JobRunRepository {
    private final JdbcTemplate jdbc;

    public JobRunRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int scheduleJobs(int jobId, LocalDateTime observedDueAt, LocalDateTime nextRun) {
        if (nextRun == null || !nextRun.isAfter(observedDueAt)) {
            throw new IllegalArgumentException("The next run must be after the observed due time");
        }

        LocalDateTime writtenAt = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        return jdbc.queryForObject("CALL SCHEDULE_DUE_RUN(?, ?, ?, ?)", Integer.class,
                jobId, observedDueAt, nextRun, writtenAt);
    }
}
