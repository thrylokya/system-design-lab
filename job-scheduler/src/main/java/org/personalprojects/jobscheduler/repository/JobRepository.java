package org.personalprojects.jobscheduler.repository;

import org.personalprojects.jobscheduler.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, Integer> {
    List<Job> findByNextRunLessThanEqualOrderByNextRunAsc(LocalDateTime cutoff);
}
