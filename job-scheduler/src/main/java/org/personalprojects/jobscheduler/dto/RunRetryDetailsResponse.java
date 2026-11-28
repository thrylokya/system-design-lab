package org.personalprojects.jobscheduler.dto;

import java.time.Instant;

public record RunRetryDetailsResponse(
        Integer retryId,
        Integer runId,
        Integer retryCount,
        String status,
        Instant runStartTime,
        Instant runEndTime,
        Instant createdDate,
        Instant lastModifiedDate) {
}
