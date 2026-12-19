package org.personalprojects.executionengine.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "job")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "job_id")
    private Integer jobId;

    @Column(name = "user_id", length = 100)
    private String userId;

    @Column(name = "created_date")
    private LocalDateTime createdDate;

    @Column(name = "lastmodified_date")
    private LocalDateTime lastModifiedDate;

    @Column(name = "cron_expression", length = 100)
    private String cronExpression;

    @Column(name = "next_run")
    private LocalDateTime nextRun;

    @Lob
    @Column(name = "script_to_run")
    private String scriptToRun;

    protected Job() {
    }

    public Job(String userId, String cronExpression, String scriptToRun,
               LocalDateTime createdDate, LocalDateTime nextRun) {
        this.userId = userId;
        this.cronExpression = cronExpression;
        this.scriptToRun = scriptToRun;
        this.createdDate = createdDate;
        this.lastModifiedDate = createdDate;
        this.nextRun = nextRun;
    }

    public Integer getJobId() {
        return jobId;
    }

    public String getUserId() {
        return userId;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public LocalDateTime getLastModifiedDate() {
        return lastModifiedDate;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public LocalDateTime getNextRun() {
        return nextRun;
    }

    public void setNextRun(LocalDateTime nextRun) {
        this.nextRun = nextRun;
    }

    public String getScriptToRun() {
        return scriptToRun;
    }
}
