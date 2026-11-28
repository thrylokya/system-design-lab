package org.personalprojects.jobscheduler.dto;

import java.time.Instant;

public record RunDetailsRequest(String status, Instant runStartTime, Instant runEndTime) {
}
