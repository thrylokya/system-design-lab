package org.personalprojects.executionengine.service;

import java.util.List;

import org.personalprojects.executionengine.RunDetailsRequest;
import org.personalprojects.executionengine.RunRetryDetailsRequest;
import org.personalprojects.executionengine.RunRetryDetailsResponse;
import org.personalprojects.executionengine.entity.RunDetails;
import org.personalprojects.executionengine.entity.RunRetryDetails;
import org.personalprojects.executionengine.repository.RunRetryDetailsDao;
import org.personalprojects.executionengine.service.exceptions.InvalidRunDetailsException;
import org.personalprojects.executionengine.service.exceptions.RunResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RunRetryDetailsService {

    private final RunDetailsService runs;
    private final RunRetryDetailsDao retries;

    RunRetryDetailsService(RunDetailsService runs, RunRetryDetailsDao retries) {
        this.runs = runs;
        this.retries = retries;
    }

    @Transactional
    public RunRetryDetailsResponse create(int jobId, int runId, RunRetryDetailsRequest request) {
        RunDetails run = runs.requireRun(jobId, runId);
        if (request.retryCount() == null || request.retryCount() < 0) {
            throw new InvalidRunDetailsException("retryCount must be a non-negative integer");
        }
        RunDetailsInput input = RunDetailsInput.from(request.status(), request.runStartTime(), request.runEndTime());
        RunRetryDetails retry = retries.save(new RunRetryDetails(
                run, request.retryCount(), input.status(), input.startTime(), input.endTime()));
        return toResponse(retry);
    }

    public List<RunRetryDetailsResponse> list(int jobId, int runId) {
        runs.requireRun(jobId, runId);
        return retries.findAllByRun_RunIdOrderByRetryIdAsc(runId).stream()
                .map(RunRetryDetailsService::toResponse)
                .toList();
    }

    public RunRetryDetailsResponse get(int jobId, int runId, int retryId) {
        return toResponse(requireRetry(jobId, runId, retryId));
    }

    @Transactional
    public RunRetryDetailsResponse update(int jobId, int runId, int retryId, RunDetailsRequest request) {
        RunRetryDetails retry = requireRetry(jobId, runId, retryId);
        RunDetailsInput input = RunDetailsInput.from(request.status(), request.runStartTime(), request.runEndTime());
        retry.updateDetails(input.status(), input.startTime(), input.endTime());
        return toResponse(retry);
    }

    private RunRetryDetails requireRetry(int jobId, int runId, int retryId) {
        runs.requireRun(jobId, runId);
        return retries.findByRetryIdAndRun_RunId(retryId, runId)
                .orElseThrow(() -> new RunResourceNotFoundException(
                        "Retry %d was not found for run %d".formatted(retryId, runId)));
    }

    private static RunRetryDetailsResponse toResponse(RunRetryDetails retry) {
        return new RunRetryDetailsResponse(
                retry.getRetryId(), retry.getRun().getRunId(), retry.getRetryCount(), retry.getStatus(),
                retry.getRunStartTime(), retry.getRunEndTime(), retry.getCreatedDate(), retry.getLastModifiedDate());
    }
}
