package org.personalprojects.jobscheduler.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.personalprojects.jobscheduler.dao.JobDao;
import org.personalprojects.jobscheduler.dto.JobRegistrationRequest;
import org.personalprojects.jobscheduler.dto.JobRegistrationResponse;
import org.personalprojects.jobscheduler.entity.Job;
import org.personalprojects.jobscheduler.service.exceptions.InvalidJobRegistrationException;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

@Service
public class JobRegistrationService {

    private final JobDao jobs;

    JobRegistrationService(JobDao jobs) {
        this.jobs = jobs;
    }

    public JobRegistrationResponse register(JobRegistrationRequest request) {
        requireText(request.userId(), "userId");
        requireText(request.cronExpression(), "cronExpression");
        requireText(request.scriptToRun(), "scriptToRun");

        if (request.userId().length() > 100) {
            throw new InvalidJobRegistrationException("userId must be at most 100 characters");
        }
        String cronExpression = request.cronExpression().strip();
        if (cronExpression.length() > 100) {
            throw new InvalidJobRegistrationException("cronExpression must be at most 100 characters");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        LocalDateTime nextRun;
        try {
            nextRun = CronExpression.parse(cronExpression).next(now);
        } catch (IllegalArgumentException exception) {
            throw new InvalidJobRegistrationException("cronExpression is invalid", exception);
        }
        if (nextRun == null) {
            throw new InvalidJobRegistrationException("cronExpression has no future run");
        }

        Job job = jobs.save(new Job(request.userId(), cronExpression, request.scriptToRun(), now, nextRun));
        return toResponse(job);
    }

    public List<JobRegistrationResponse> list() {
        return jobs.findAllByOrderByJobIdAsc().stream()
                .map(JobRegistrationService::toResponse)
                .toList();
    }

    public Optional<JobRegistrationResponse> findById(int jobId) {
        return jobs.findById(jobId).map(JobRegistrationService::toResponse);
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidJobRegistrationException(field + " is required");
        }
    }

    private static JobRegistrationResponse toResponse(Job job) {
        return new JobRegistrationResponse(
                job.getJobId(),
                job.getUserId(),
                job.getCronExpression(),
                job.getScriptToRun(),
                toInstant(job.getCreatedDate()),
                toInstant(job.getLastModifiedDate()),
                toInstant(job.getNextRun()));
    }

    private static Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }
}
