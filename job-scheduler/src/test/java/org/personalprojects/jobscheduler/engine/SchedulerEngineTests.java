package org.personalprojects.jobscheduler.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.personalprojects.jobscheduler.dao.RunDetailsDao;
import org.personalprojects.jobscheduler.dto.JobRegistrationRequest;
import org.personalprojects.jobscheduler.dto.JobRegistrationResponse;
import org.personalprojects.jobscheduler.repository.JobRunRepository;
import org.personalprojects.jobscheduler.service.JobRegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
class SchedulerEngineTests {

    @Autowired
    private JobRegistrationService registration;

    @Autowired
    private SchedulerEngine scheduler;

    @Autowired
    private RunDetailsDao runs;

    @Autowired
    private JobRunRepository jobRuns;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void schedulesRegisteredJobAtItsNextRunAndAdvancesTheSchedule() {
        JobRegistrationResponse job = registerJobDueLater(2);
        LocalDateTime dueAt = LocalDateTime.ofInstant(job.nextRun(), ZoneOffset.UTC);

        scheduler.scheduleDueJobs(dueAt.minus(1, ChronoUnit.MICROS));
        assertThat(runs.findAllByJob_JobIdOrderByRunIdAsc(job.jobId())).isEmpty();

        scheduler.scheduleDueJobs(dueAt);
        scheduler.scheduleDueJobs(dueAt);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(runs.findAllByJob_JobIdOrderByRunIdAsc(job.jobId())).hasSize(1);
            assertThat(registration.findById(job.jobId())).hasValueSatisfying(updated ->
                    assertThat(updated.nextRun()).isEqualTo(dueAt.plusDays(1).toInstant(ZoneOffset.UTC)));
        });
    }

    @Test
    void concurrentClaimsForOneOccurrenceCreateOneRun() throws Exception {
        JobRegistrationResponse job = registerJobDueLater(4);
        LocalDateTime dueAt = LocalDateTime.ofInstant(job.nextRun(), ZoneOffset.UTC);
        LocalDateTime nextRun = dueAt.plusDays(1);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Integer> claim = () -> {
            start.await(5, TimeUnit.SECONDS);
            return jobRuns.scheduleJobs(job.jobId(), dueAt, nextRun);
        };

        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(claim);
            var second = executor.submit(claim);
            assertThat(List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(1, 0);
        } finally {
            executor.shutdownNow();
        }

        assertThat(runs.findAllByJob_JobIdOrderByRunIdAsc(job.jobId())).hasSize(1);
        assertThat(registration.findById(job.jobId())).hasValueSatisfying(updated ->
                assertThat(updated.nextRun()).isEqualTo(nextRun.toInstant(ZoneOffset.UTC)));
    }

    @Test
    void rollingBackTheClaimLeavesTheOccurrencePending() {
        JobRegistrationResponse job = registerJobDueLater(4);
        LocalDateTime dueAt = LocalDateTime.ofInstant(job.nextRun(), ZoneOffset.UTC);

        transactions.executeWithoutResult(transaction -> {
            assertThat(jobRuns.scheduleJobs(job.jobId(), dueAt, dueAt.plusDays(1))).isEqualTo(1);
            transaction.setRollbackOnly();
        });

        assertThat(runs.findAllByJob_JobIdOrderByRunIdAsc(job.jobId())).isEmpty();
        assertThat(registration.findById(job.jobId())).hasValueSatisfying(updated ->
                assertThat(updated.nextRun()).isEqualTo(job.nextRun()));
    }

    private JobRegistrationResponse registerJobDueLater(int hoursAhead) {
        int hour = LocalDateTime.now(ZoneOffset.UTC).plusHours(hoursAhead).getHour();
        String cron = "0 0 %d * * *".formatted(hour);
        return registration.register(new JobRegistrationRequest("test-user", cron, "exit 0"));
    }
}
