package org.personalprojects.executionengine;

import java.time.Instant;

public record RunRetryDetailsRequest(Integer retryCount, String status, Instant runStartTime, Instant runEndTime) {
}
