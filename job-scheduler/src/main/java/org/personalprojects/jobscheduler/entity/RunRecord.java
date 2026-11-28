package org.personalprojects.jobscheduler.entity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import org.personalprojects.jobscheduler.enums.StatusEnum;

@MappedSuperclass
abstract class RunRecord {

    @Column(name = "status", length = 50)
    private StatusEnum status;

    public void setStatus(StatusEnum status) {
        this.status = status;
    }

    public void setRunStartTime(LocalDateTime runStartTime) {
        this.runStartTime = runStartTime;
    }

    public void setRunEndTime(LocalDateTime runEndTime) {
        this.runEndTime = runEndTime;
    }

    public void setLastModifiedDate(LocalDateTime lastModifiedDate) {
        this.lastModifiedDate = lastModifiedDate;
    }

    @Column(name = "run_start_time")
    private LocalDateTime runStartTime;

    @Column(name = "run_end_time")
    private LocalDateTime runEndTime;

    @Column(name = "created_date")
    private LocalDateTime createdDate;

    @Column(name = "lastmodified_date")
    private LocalDateTime lastModifiedDate;

    protected RunRecord() {
    }

    protected RunRecord(StatusEnum status, LocalDateTime runStartTime, LocalDateTime runEndTime) {
        updateDetails(status, runStartTime, runEndTime);
        createdDate = lastModifiedDate;
    }

    public void updateDetails(StatusEnum status, LocalDateTime runStartTime, LocalDateTime runEndTime) {
        this.status = status;
        this.runStartTime = runStartTime;
        this.runEndTime = runEndTime;
        lastModifiedDate = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }

    public StatusEnum getStatus() {
        return status;
    }

    public Instant getRunStartTime() {
        return toInstant(runStartTime);
    }

    public Instant getRunEndTime() {
        return toInstant(runEndTime);
    }

    public Instant getCreatedDate() {
        return toInstant(createdDate);
    }

    public Instant getLastModifiedDate() {
        return toInstant(lastModifiedDate);
    }

    private static Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }
}
