package org.personalprojects.jobscheduler.repository;

import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.personalprojects.jobscheduler.entity.Job;

import java.time.LocalDateTime;


@Repository
@Transactional
public class JobRunRepository {
    @Autowired
    JobRepository jobRepository;
    @Autowired
    RunRepository runRepository;

    public void scheduleJobs(Job job, LocalDateTime nextRun){
        RunDetails runDetails = new RunDetails(job, StatusEnum.CREATED.name(), null, null);
        job.setNextRun(nextRun);
        runRepository.save(runDetails);
        jobRepository.save(job);
    }
}
