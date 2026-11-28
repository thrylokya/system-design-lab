package org.personalprojects.jobscheduler.repository;

import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RunRepository extends JpaRepository<RunDetails, Integer> {
    List<RunDetails> getByStatus(StatusEnum status);
}
