package org.personalprojects.jobscheduler.dto;

import java.time.Instant;

public record RunRetryDetailsRequest(Integer retryCount, String status, Instant runStartTime, Instant runEndTime) {
}
