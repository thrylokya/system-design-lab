package org.personalprojects.jobscheduler.engine;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.personalprojects.jobscheduler.entity.Job;
import org.personalprojects.jobscheduler.repository.JobRepository;
import org.personalprojects.jobscheduler.repository.JobRunRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

@Service
public class SchedulerEngine {
    private final JobRepository jobRepository;
    private final JobRunRepository jobRunRepository;
    ExecutorService executorService = Executors.newFixedThreadPool(10);

    SchedulerEngine(JobRepository jobRepository, JobRunRepository runRepository) {
        this.jobRepository = jobRepository;
        this.jobRunRepository = runRepository;
    }

    @Scheduled(fixedRate = 1000)
    public void schedule() {
        scheduleDueJobs(LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS));
    }

    void scheduleDueJobs(LocalDateTime cutoff) {
        List<Job> jobs = jobRepository.findByNextRunLessThanEqualOrderByNextRunAsc(cutoff);
        for (Job job : jobs) {
            int jobId = job.getJobId();
            LocalDateTime observedDueAt = job.getNextRun();
            String cronExpression = job.getCronExpression();
            executorService.submit(() -> {
                System.out.println("picking up the job" + Thread.currentThread().getName());
                LocalDateTime nextRun = CronExpression.parse(cronExpression).next(cutoff);
                jobRunRepository.scheduleJobs(jobId, observedDueAt, nextRun);
            });
        }
    }
}
