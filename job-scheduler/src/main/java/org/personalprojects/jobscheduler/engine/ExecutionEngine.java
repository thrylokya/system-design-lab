package org.personalprojects.jobscheduler.engine;

import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.queue.JobQueue;
import org.personalprojects.jobscheduler.repository.RunRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class ExecutionEngine {
    @Autowired
    private RunRepository runRepository;
    private static final int MAX_SIZE = 10;

    public void execute() {
        if(JobQueue.getSize() >= MAX_SIZE){
            List<RunDetails> runDetails = runRepository.getByStatus(StatusEnum.CREATED);
            runDetails.forEach(run -> {
                run.setRunStartTime(LocalDateTime.now());
                run.setLastModifiedDate(LocalDateTime.now());
                runRepository.saveAndFlush(run);
                JobQueue.enqueue(run.getRunId());
            });
        }
    }

    public void executeJob() {
        while (true) {
            if (!JobQueue.isEmpty()) {
                int runId = JobQueue.dequeue();
                RunDetails runDetails = runRepository.getReferenceById(runId);
                runDetails.setStatus(StatusEnum.RUNNING);
                runRepository.saveAndFlush(runDetails);
                String script = runDetails.getJob().getScriptToRun();
                int exitCode = executeScript(script);
                runDetails.setStatus(exitCode == 0 ? StatusEnum.COMPLETED : StatusEnum.ERRORED);
                runRepository.saveAndFlush(runDetails);
            }
        }
    }

    private int executeScript(String script) {
        try {
            ProcessBuilder builder = new ProcessBuilder(
                    "/bin/bash",
                    "-c",
                    script
            );
            Process process = builder.start();
            builder.redirectErrorStream(true);
            boolean finished = process.waitFor(
                    5, TimeUnit.MINUTES
            );

            if (!finished) {
                process.destroyForcibly();
                process.waitFor();
                throw new IllegalStateException("Job timed out");
            }

            return process.exitValue();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

}