package org.personalprojects.jobscheduler.controller;

import java.net.URI;
import java.util.List;

import org.personalprojects.jobscheduler.dto.JobRegistrationRequest;
import org.personalprojects.jobscheduler.dto.JobRegistrationResponse;
import org.personalprojects.jobscheduler.service.exceptions.InvalidJobRegistrationException;
import org.personalprojects.jobscheduler.service.JobRegistrationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/jobs")
class JobRegistrationController {

    private final JobRegistrationService registrations;

    JobRegistrationController(JobRegistrationService registrations) {
        this.registrations = registrations;
    }

    @PostMapping
    ResponseEntity<JobRegistrationResponse> register(@RequestBody JobRegistrationRequest request) {
        JobRegistrationResponse job = registrations.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{jobId}")
                .buildAndExpand(job.jobId())
                .toUri();
        return ResponseEntity.created(location).body(job);
    }

    @GetMapping
    List<JobRegistrationResponse> list() {
        return registrations.list();
    }

    @GetMapping("/{jobId}")
    JobRegistrationResponse get(@PathVariable("jobId") int jobId) {
        return registrations.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Job %d was not found".formatted(jobId)));
    }

    @ExceptionHandler(InvalidJobRegistrationException.class)
    ProblemDetail handleInvalidRegistration(InvalidJobRegistrationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }
}
