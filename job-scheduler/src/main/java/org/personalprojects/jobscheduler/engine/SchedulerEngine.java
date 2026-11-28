package org.personalprojects.jobscheduler.engine;

import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;
import org.personalprojects.jobscheduler.entity.Job;
import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.repository.JobRepository;
import org.personalprojects.jobscheduler.repository.RunRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SchedulerEngine {
    @Autowired
    JobRepository jobRepository;
    @Autowired
    RunRepository runRepository;

    public void schedule(){
        long lastRunTime = System.currentTimeMillis();
        while(true){
            if(System.currentTimeMillis() > lastRunTime){
                List<Job> jobs = jobRepository.getJobsByNextRunBefore(System.currentTimeMillis());
                List<RunDetails> runs = new ArrayList<>();
                jobs.forEach(job -> {
                    long nextRun = getNextRun(job.getCronExpression());
                    runs.add(new RunDetails(job, StatusEnum.CREATED,null, null));
                    job.setNextRun(nextRun);
                });
                runRepository.saveAll(runs);
                jobRepository.saveAll(jobs);
            }
        }
    }

    private long getNextRun(String cronExpression) {
        CronParser parser = new CronParser(
                CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX)
        );

        // Parse and validate the 5-field cron expression
        Cron cron = parser.parse(cronExpression);
        cron.validate();

        // Reference time in the job's configured timezone
        ZonedDateTime now = ZonedDateTime.now(
                ZoneId.of("Asia/Kolkata")
        );

        // Calculate the next valid cron occurrence
        ZonedDateTime nextRun = ExecutionTime.forCron(cron)
                .nextExecution(now)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No next execution for: " + cronExpression
                        )
                );

        // Return epoch seconds
        return nextRun.toEpochSecond();
    }
}
