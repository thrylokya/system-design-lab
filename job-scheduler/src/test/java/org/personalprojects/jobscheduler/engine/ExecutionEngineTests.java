package org.personalprojects.jobscheduler.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.personalprojects.jobscheduler.dto.JobRegistrationRequest;
import org.personalprojects.jobscheduler.dto.RunDetailsRequest;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.service.JobRegistrationService;
import org.personalprojects.jobscheduler.service.RunDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class ExecutionEngineTests {

    @Autowired
    private JobRegistrationService registration;

    @Autowired
    private RunDetailsService runs;

    @Autowired
    private WebApplicationContext webContext;

    @ParameterizedTest
    @CsvSource({"0, COMPLETED", "7, ERRORED"})
    void recordsTheScriptExitStatusInTheBackgroundWorker(int exitCode, StatusEnum expectedStatus) {
        int jobId = registration.register(
                new JobRegistrationRequest("test-user", "0 0 0 1 1 *", "exit " + exitCode)).jobId();
        int runId = runs.create(jobId, new RunDetailsRequest(StatusEnum.CREATED.name(), null, null)).runId();

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(runs.get(jobId, runId).status()).isEqualTo(expectedStatus.name()));
    }

    @Test
    void registeredCronJobRunsAutomatically() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        ZonedDateTime dueAt = ZonedDateTime.now(ZoneOffset.UTC).plusSeconds(8).truncatedTo(ChronoUnit.SECONDS);
        String cron = "%d %d %d %d %d *".formatted(
                dueAt.getSecond(), dueAt.getMinute(), dueAt.getHour(), dueAt.getDayOfMonth(), dueAt.getMonthValue());
        String request = """
                {"userId":"phase0-cron-test","cronExpression":"%s","scriptToRun":"exit 0"}
                """.formatted(cron);

        String location = mvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nextRun").value(dueAt.toInstant().toString()))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        String runsPath = URI.create(location).getPath() + "/runs";

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                mvc.perform(get(runsPath))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].status", contains(StatusEnum.COMPLETED.name()))));
    }
}
