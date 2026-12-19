package org.personalprojects.executionengine;

import java.time.Instant;

public record RunDetailsRequest(String status, Instant runStartTime, Instant runEndTime) {
}
