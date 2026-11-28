package org.personalprojects.jobscheduler.controller;

import java.net.URI;
import java.util.List;

import org.personalprojects.jobscheduler.dto.RunDetailsRequest;
import org.personalprojects.jobscheduler.dto.RunDetailsResponse;
import org.personalprojects.jobscheduler.dto.RunRetryDetailsRequest;
import org.personalprojects.jobscheduler.dto.RunRetryDetailsResponse;
import org.personalprojects.jobscheduler.service.exceptions.InvalidRunDetailsException;
import org.personalprojects.jobscheduler.service.RunDetailsService;
import org.personalprojects.jobscheduler.service.exceptions.RunResourceNotFoundException;
import org.personalprojects.jobscheduler.service.RunRetryDetailsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/jobs/{jobId}/runs")
class JobRunController {

    private final RunDetailsService runs;
    private final RunRetryDetailsService retries;

    JobRunController(RunDetailsService runs, RunRetryDetailsService retries) {
        this.runs = runs;
        this.retries = retries;
    }

    @PostMapping
    ResponseEntity<RunDetailsResponse> createRun(@PathVariable int jobId, @RequestBody RunDetailsRequest request) {
        RunDetailsResponse run = runs.create(jobId, request);
        return ResponseEntity.created(locationFor(run.runId())).body(run);
    }

    @GetMapping
    List<RunDetailsResponse> listRuns(@PathVariable int jobId) {
        return runs.list(jobId);
    }

    @GetMapping("/{runId}")
    RunDetailsResponse getRun(@PathVariable int jobId, @PathVariable int runId) {
        return runs.get(jobId, runId);
    }

    @PutMapping("/{runId}")
    RunDetailsResponse updateRun(@PathVariable int jobId, @PathVariable int runId,
                                 @RequestBody RunDetailsRequest request) {
        return runs.update(jobId, runId, request);
    }

    @PostMapping("/{runId}/retries")
    ResponseEntity<RunRetryDetailsResponse> createRetry(@PathVariable int jobId, @PathVariable int runId,
                                                        @RequestBody RunRetryDetailsRequest request) {
        RunRetryDetailsResponse retry = retries.create(jobId, runId, request);
        return ResponseEntity.created(locationFor(retry.retryId())).body(retry);
    }

    @GetMapping("/{runId}/retries")
    List<RunRetryDetailsResponse> listRetries(@PathVariable int jobId, @PathVariable int runId) {
        return retries.list(jobId, runId);
    }

    @GetMapping("/{runId}/retries/{retryId}")
    RunRetryDetailsResponse getRetry(@PathVariable int jobId, @PathVariable int runId, @PathVariable int retryId) {
        return retries.get(jobId, runId, retryId);
    }

    @PutMapping("/{runId}/retries/{retryId}")
    RunRetryDetailsResponse updateRetry(@PathVariable int jobId, @PathVariable int runId, @PathVariable int retryId,
                                        @RequestBody RunDetailsRequest request) {
        return retries.update(jobId, runId, retryId, request);
    }

    @ExceptionHandler(InvalidRunDetailsException.class)
    ProblemDetail handleInvalidDetails(InvalidRunDetailsException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(RunResourceNotFoundException.class)
    ProblemDetail handleMissingResource(RunResourceNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    private URI locationFor(int id) {
        return ServletUriComponentsBuilder.fromCurrentRequest().pathSegment(Integer.toString(id)).build().toUri();
    }
}
