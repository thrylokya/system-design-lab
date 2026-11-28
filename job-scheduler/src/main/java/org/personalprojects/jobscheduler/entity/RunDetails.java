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
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import org.personalprojects.jobscheduler.enums.StatusEnum;

@Entity
@Table(name = "run_details")
public class RunDetails extends RunRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "run_details_id")
    @SequenceGenerator(name = "run_details_id", sequenceName = "run_details_id_seq", allocationSize = 1)
    @Column(name = "run_id")
    private Integer runId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private Job job;

    protected RunDetails() {
    }

    public RunDetails(Job job, StatusEnum status, LocalDateTime runStartTime, LocalDateTime runEndTime) {
        super(status, runStartTime, runEndTime);
        this.job = job;
    }


    public Integer getRunId() {
        return runId;
    }

    public Job getJob() {
        return job;
    }
}
