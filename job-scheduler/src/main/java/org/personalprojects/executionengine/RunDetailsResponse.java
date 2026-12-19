package org.personalprojects.executionengine;

import java.time.Instant;

public record RunDetailsResponse(
        Integer runId,
        Integer jobId,
        String status,
        Instant runStartTime,
        Instant runEndTime,
        Instant createdDate,
        Instant lastModifiedDate) {
}
