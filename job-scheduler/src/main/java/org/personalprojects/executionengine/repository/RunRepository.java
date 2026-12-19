package org.personalprojects.executionengine.repository;

import org.personalprojects.executionengine.entity.RunDetails;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RunRepository extends JpaRepository<RunDetails, Integer> {
    List<RunDetails> getByStatus(String status, Limit limit);

    @Query("select run from RunDetails run join fetch run.job where run.runId = :runId")
    Optional<RunDetails> findWithJobByRunId(@Param("runId") int runId);
}
