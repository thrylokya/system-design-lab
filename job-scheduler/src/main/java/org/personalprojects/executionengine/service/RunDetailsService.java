package org.personalprojects.executionengine.service;

import java.util.List;

import org.personalprojects.executionengine.JobDao;
import org.personalprojects.executionengine.RunDetailsRequest;
import org.personalprojects.executionengine.RunDetailsResponse;
import org.personalprojects.executionengine.entity.Job;
import org.personalprojects.executionengine.entity.RunDetails;
import org.personalprojects.executionengine.repository.RunDetailsDao;
import org.personalprojects.executionengine.service.exceptions.RunResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RunDetailsService {

    private final JobDao jobs;
    private final RunDetailsDao runs;

    RunDetailsService(JobDao jobs, RunDetailsDao runs) {
        this.jobs = jobs;
        this.runs = runs;
    }

    @Transactional
    public RunDetailsResponse create(int jobId, RunDetailsRequest request) {
        Job job = requireJob(jobId);
        RunDetailsInput input = RunDetailsInput.from(request.status(), request.runStartTime(), request.runEndTime());
        RunDetails run = runs.save(new RunDetails(job, input.status(), input.startTime(), input.endTime()));
        return toResponse(run);
    }

    public List<RunDetailsResponse> list(int jobId) {
        requireJob(jobId);
        return runs.findAllByJob_JobIdOrderByRunIdAsc(jobId).stream()
                .map(RunDetailsService::toResponse)
                .toList();
    }

    public RunDetailsResponse get(int jobId, int runId) {
        return toResponse(requireRun(jobId, runId));
    }

    @Transactional
    public RunDetailsResponse update(int jobId, int runId, RunDetailsRequest request) {
        RunDetails run = requireRun(jobId, runId);
        RunDetailsInput input = RunDetailsInput.from(request.status(), request.runStartTime(), request.runEndTime());
        run.updateDetails(input.status(), input.startTime(), input.endTime());
        return toResponse(run);
    }

    RunDetails requireRun(int jobId, int runId) {
        return runs.findByRunIdAndJob_JobId(runId, jobId)
                .orElseThrow(() -> new RunResourceNotFoundException(
                        "Run %d was not found for job %d".formatted(runId, jobId)));
    }

    private Job requireJob(int jobId) {
        return jobs.findById(jobId)
                .orElseThrow(() -> new RunResourceNotFoundException("Job %d was not found".formatted(jobId)));
    }

    private static RunDetailsResponse toResponse(RunDetails run) {
        return new RunDetailsResponse(
                run.getRunId(), run.getJob().getJobId(), run.getStatus(), run.getRunStartTime(),
                run.getRunEndTime(), run.getCreatedDate(), run.getLastModifiedDate());
    }
}
