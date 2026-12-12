package org.personalprojects.jobscheduler.engine;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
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
    Sched

    SchedulerEngine(JobRepository jobRepository, JobRunRepository runRepository) {
        this.jobRepository = jobRepository;
        this.jobRunRepository = runRepository;
    }

    @Scheduled(fixedRate = 1000)
    public void schedule() {
        scheduleDueJobs(LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS));
    }

    void scheduleDueJobs(LocalDateTime cutoff) {
        List<Job> jobs = jobRepository.findByNextRunLessThanEqual(cutoff);
        for (Job job : jobs) {
            LocalDateTime nextRun = CronExpression.parse(job.getCronExpression()).next(cutoff);
            jobRunRepository.scheduleJobs(job, nextRun);
        }
    }
}
