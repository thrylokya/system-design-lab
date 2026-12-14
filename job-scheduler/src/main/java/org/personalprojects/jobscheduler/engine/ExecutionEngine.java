package org.personalprojects.jobscheduler.engine;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ExecutionEngine {
    private static final Logger log = LoggerFactory.getLogger(ExecutionEngine.class);

    private final RunRepository runRepository;
    private final Duration scriptTimeout;
    private final ExecutorService workerExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService jobExecutor = Executors.newFixedThreadPool(10);
    private Future<?> workerTask;

    @Autowired
    public ExecutionEngine(RunRepository runRepository) {
        this(runRepository, Duration.ofMinutes(5));
    }

    ExecutionEngine(RunRepository runRepository, Duration scriptTimeout) {
        this.runRepository = runRepository;
        this.scriptTimeout = scriptTimeout;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startWorker() {
        workerTask = workerExecutor.submit(this::executeJob);
    }

    @PreDestroy
    public void stopWorker() {
        if (workerTask != null) {
            workerTask.cancel(true);
        }
        workerExecutor.shutdown();
        try {
            if (!workerExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                log.warn("Execution worker did not stop within five seconds");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @Scheduled(fixedDelay = 1000)
    public void execute() {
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
        {
            while (!Thread.currentThread().isInterrupted()) {
                jobExecutor.submit(() -> {
                    try {
                        executeRun(JobQueue.dequeue());
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                });
            }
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
