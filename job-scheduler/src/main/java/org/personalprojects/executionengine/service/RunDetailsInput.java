package org.personalprojects.executionengine.service;

import org.personalprojects.executionengine.service.exceptions.InvalidRunDetailsException;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

record RunDetailsInput(String status, LocalDateTime startTime, LocalDateTime endTime) {

    static RunDetailsInput from(String status, Instant startTime, Instant endTime) {
        if (status == null || status.isBlank()) {
            throw new InvalidRunDetailsException("status is required");
        }
        String normalizedStatus = status.strip();
        if (normalizedStatus.length() > 50) {
            throw new InvalidRunDetailsException("status must be at most 50 characters");
        }
        if (startTime != null && endTime != null && endTime.isBefore(startTime)) {
            throw new InvalidRunDetailsException("runEndTime must be on or after runStartTime");
        }
        try {
            return new RunDetailsInput(normalizedStatus, toUtc(startTime), toUtc(endTime));
        } catch (DateTimeException exception) {
            throw new InvalidRunDetailsException("Run timestamps are outside the supported range", exception);
        }
    }

    private static LocalDateTime toUtc(Instant time) {
        return time == null ? null : LocalDateTime.ofInstant(time.truncatedTo(ChronoUnit.MICROS), ZoneOffset.UTC);
    }
}
