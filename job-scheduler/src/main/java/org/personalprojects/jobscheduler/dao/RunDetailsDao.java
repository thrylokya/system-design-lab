package org.personalprojects.jobscheduler.dao;

import java.util.List;
import java.util.Optional;

import org.personalprojects.jobscheduler.entity.RunDetails;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RunDetailsDao extends JpaRepository<RunDetails, Integer> {

    List<RunDetails> findAllByJob_JobIdOrderByRunIdAsc(int jobId);

    Optional<RunDetails> findByRunIdAndJob_JobId(int runId, int jobId);
}
