package org.personalprojects.jobscheduler.dto;

import java.time.Instant;

public record JobRegistrationResponse(
        Integer jobId,
        String userId,
        String cronExpression,
        String scriptToRun,
        Instant createdDate,
        Instant lastModifiedDate,
        Instant nextRun) {
}
