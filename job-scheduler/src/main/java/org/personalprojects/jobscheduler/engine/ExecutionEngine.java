package org.personalprojects.jobscheduler.engine;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import jakarta.annotation.PreDestroy;
import jakarta.persistence.EntityNotFoundException;
import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.queue.JobQueue;
import org.personalprojects.jobscheduler.repository.RunRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "scheduler.execution.enabled", havingValue = "true", matchIfMissing = true)
public class ExecutionEngine {
    private static final Logger log = LoggerFactory.getLogger(ExecutionEngine.class);
    private static final int DEFAULT_WORKER_COUNT = 10;

    private final RunRepository runRepository;
    private final Duration scriptTimeout;
    private final int workerCount;
    private final ExecutorService workerExecutor;
    private boolean workersStarted;

    public ExecutionEngine(RunRepository runRepository) {
        this(runRepository, Duration.ofMinutes(5), DEFAULT_WORKER_COUNT);
    }

    @Autowired
    ExecutionEngine(RunRepository runRepository,
                    @Value("${scheduler.execution.workers:" + DEFAULT_WORKER_COUNT + "}") int workerCount) {
        this(runRepository, Duration.ofMinutes(5), workerCount);
    }

    ExecutionEngine(RunRepository runRepository, Duration scriptTimeout, int workerCount) {
        this.runRepository = runRepository;
        this.scriptTimeout = scriptTimeout;
        this.workerCount = workerCount;
        this.workerExecutor = Executors.newFixedThreadPool(workerCount);
    }

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void startWorker() {
        if (workersStarted || workerExecutor.isShutdown()) {
            return;
        }
        workersStarted = true;
        for (int worker = 0; worker < workerCount; worker++) {
            workerExecutor.execute(this::executeJob);
        }
    }

    @PreDestroy
    public void stopWorker() {
        synchronized (this) {
            if (!workerExecutor.isShutdown()) {
                workerExecutor.shutdownNow();
            }
        }
        try {
            if (!workerExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                log.warn("Execution workers did not stop within five seconds");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @Scheduled(fixedDelay = 1000)
    public synchronized void execute() {
        if (workerExecutor.isShutdown()) {
            return;
        }
        int remainingCapacity = JobQueue.getRemainingCapacity();
        if (remainingCapacity == 0) {
            return;
        }
        List<RunDetails> runDetails = runRepository.getByStatus(StatusEnum.CREATED.name(), Limit.of(remainingCapacity));
        runDetails.forEach(run -> {
            LocalDateTime dispatchedAt = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
            run.setRunStartTime(dispatchedAt);
            run.setLastModifiedDate(dispatchedAt);
            run.setStatus(StatusEnum.RUNNING.name());
            runRepository.saveAndFlush(run);
            JobQueue.enqueue(run.getRunId());
        });
    }

    public void executeJob() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                int runId = JobQueue.dequeue();
                try {
                    executeRun(runId);
                } catch (RuntimeException failure) {
                    log.error("Execution failed for run {}", runId, failure);
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    void executeRun(int runId) throws InterruptedException {
        RunDetails run = runRepository.findWithJobByRunId(runId)
                .orElseThrow(() -> new EntityNotFoundException("Run " + runId + " was not found"));
        StatusEnum result = StatusEnum.ERRORED;
        try {
            int exitCode = executeScript(run.getJob().getScriptToRun());
            result = exitCode == 0 ? StatusEnum.COMPLETED : StatusEnum.ERRORED;
        } catch (IOException | TimeoutException failure) {
            log.warn("Run {} failed to execute: {}", runId, failure.getMessage());
        } finally {
            LocalDateTime finishedAt = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
            run.setStatus(result.name());
            run.setRunEndTime(finishedAt);
            run.setLastModifiedDate(finishedAt);
            runRepository.saveAndFlush(run);
        }
    }

    private int executeScript(String script) throws IOException, InterruptedException, TimeoutException {
        Process process = new ProcessBuilder("/bin/bash", "-c", script)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        try {
            if (!process.waitFor(scriptTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new TimeoutException("Script exceeded its execution timeout of " + scriptTimeout);
            }
            return process.exitValue();
        } finally {
            if (process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                if (!process.waitFor(2, TimeUnit.SECONDS)) {
                    log.warn("Script process {} did not exit after termination was requested", process.pid());
                }
            }
        }
    }

}
