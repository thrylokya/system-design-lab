package org.personalprojects.jobscheduler.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.personalprojects.jobscheduler.dao.RunDetailsDao;
import org.personalprojects.jobscheduler.dto.JobRegistrationRequest;
import org.personalprojects.jobscheduler.dto.JobRegistrationResponse;
import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.service.JobRegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SchedulerEngineTests {

    @Autowired
    private JobRegistrationService registration;

    @Autowired
    private SchedulerEngine scheduler;

    @Autowired
    private RunDetailsDao runs;

    @Test
    void schedulesRegisteredJobAtItsNextRunAndAdvancesTheSchedule() {
        JobRegistrationResponse job = registration.register(
                new JobRegistrationRequest("test-user", "0 0 * * * *", "exit 0"));
        LocalDateTime dueAt = LocalDateTime.ofInstant(job.nextRun(), ZoneOffset.UTC);

        scheduler.scheduleDueJobs(dueAt.minus(1, ChronoUnit.MICROS));
        assertThat(runs.findAllByJob_JobIdOrderByRunIdAsc(job.jobId())).isEmpty();

        scheduler.scheduleDueJobs(dueAt);
        scheduler.scheduleDueJobs(dueAt);

        assertThat(runs.findAllByJob_JobIdOrderByRunIdAsc(job.jobId()))
                .extracting(RunDetails::getStatus)
                .containsExactly(StatusEnum.CREATED.name());
        assertThat(registration.findById(job.jobId())).hasValueSatisfying(updated ->
                assertThat(updated.nextRun()).isEqualTo(dueAt.plusHours(1).toInstant(ZoneOffset.UTC)));
    }
}
