package org.personalprojects.jobscheduler.dao;

import java.util.List;
import java.util.Optional;

import org.personalprojects.jobscheduler.entity.RunRetryDetails;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RunRetryDetailsDao extends JpaRepository<RunRetryDetails, Integer> {

    List<RunRetryDetails> findAllByRun_RunIdOrderByRetryIdAsc(int runId);

    Optional<RunRetryDetails> findByRetryIdAndRun_RunId(int retryId, int runId);
}
