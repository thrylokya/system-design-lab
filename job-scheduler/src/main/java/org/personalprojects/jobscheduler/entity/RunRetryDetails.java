package org.personalprojects.jobscheduler.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.personalprojects.jobscheduler.enums.StatusEnum;

@Entity
@Table(name = "run_retry_details")
public class RunRetryDetails extends RunRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "retry_id")
    private Integer retryId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private RunDetails run;

    @Column(name = "retry_count")
    private Integer retryCount;

    protected RunRetryDetails() {
    }

    public RunRetryDetails(RunDetails run, int retryCount, StatusEnum status,
                           LocalDateTime runStartTime, LocalDateTime runEndTime) {
        super(status, runStartTime, runEndTime);
        this.run = run;
        this.retryCount = retryCount;
    }

    public Integer getRetryId() {
        return retryId;
    }

    public RunDetails getRun() {
        return run;
    }

    public Integer getRetryCount() {
        return retryCount;
    }
}
