package org.personalprojects.jobscheduler.dto;

public record JobRegistrationRequest(String userId, String cronExpression, String scriptToRun) {
}
