package org.personalprojects.jobscheduler.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.personalprojects.jobscheduler.entity.Job;
import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.queue.JobQueue;
import org.personalprojects.jobscheduler.repository.RunRepository;

@ExtendWith(MockitoExtension.class)
class ExecutionEngineProcessTests {

    @Mock
    private RunRepository runRepository;

    @Test
    void workerContinuesAfterTimeoutAndLaunchFailure() {
        ExecutionEngine engine = new ExecutionEngine(runRepository, Duration.ofSeconds(2));
        RunDetails timedOut = stubRun(1, "exec sleep 30");
        RunDetails launchFailure = stubRun(2, "exit \0");
        RunDetails verboseSuccess = stubRun(3, "printf '%262144s' x; printf '%262144s' x >&2");

        try (MockedStatic<JobQueue> queue = mockStatic(JobQueue.class)) {
            queue.when(JobQueue::dequeue).thenReturn(1, 2, 3).thenThrow(InterruptedException.class);

            engine.executeJob();
        } finally {
            Thread.interrupted();
            engine.stopWorker();
        }

        assertThat(timedOut.getStatus()).isEqualTo(StatusEnum.ERRORED.name());
        assertThat(timedOut.getRunEndTime()).isNotNull();
        assertThat(launchFailure.getStatus()).isEqualTo(StatusEnum.ERRORED.name());
        assertThat(verboseSuccess.getStatus()).isEqualTo(StatusEnum.COMPLETED.name());
        verify(runRepository).saveAndFlush(timedOut);
        verify(runRepository).saveAndFlush(launchFailure);
        verify(runRepository).saveAndFlush(verboseSuccess);
    }

    @Test
    void stoppingWorkerTerminatesActiveProcessAndRecordsItsEnd(@TempDir Path directory) throws Exception {
        Path pidFile = directory.resolve("script.pid");
        String quotedPath = "'" + pidFile.toString().replace("'", "'\"'\"'") + "'";
        RunDetails run = stubRun(1, "echo $$ > " + quotedPath + "; exec sleep 30");
        ExecutionEngine engine = new ExecutionEngine(runRepository) {
            @Override
            public void executeJob() {
                try (MockedStatic<JobQueue> queue = mockStatic(JobQueue.class)) {
                    queue.when(JobQueue::dequeue).thenReturn(1).thenThrow(InterruptedException.class);
                    super.executeJob();
                }
            }
        };

        ProcessHandle child = null;
        try {
            engine.startWorker();
            await().atMost(Duration.ofSeconds(5)).until(() -> Files.exists(pidFile) && Files.size(pidFile) > 0);
            child = ProcessHandle.of(Long.parseLong(Files.readString(pidFile).strip())).orElseThrow();
            assertThat(child.isAlive()).isTrue();

            engine.stopWorker();

            assertThat(child.isAlive()).isFalse();
            assertThat(run.getStatus()).isEqualTo(StatusEnum.ERRORED.name());
            assertThat(run.getRunEndTime()).isNotNull();
            verify(runRepository).saveAndFlush(run);
        } finally {
            engine.stopWorker();
            if (child != null && child.isAlive()) {
                child.destroyForcibly();
            }
        }
    }

    private RunDetails stubRun(int runId, String script) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Job job = new Job("phase0-process-test", "0 0 0 1 1 *", script, now, null);
        RunDetails run = new RunDetails(job, StatusEnum.RUNNING.name(), now, null);
        when(runRepository.findWithJobByRunId(runId)).thenReturn(Optional.of(run));
        return run;
    }
}
