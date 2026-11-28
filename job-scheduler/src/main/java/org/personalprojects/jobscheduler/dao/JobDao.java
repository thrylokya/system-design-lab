package org.personalprojects.jobscheduler.dao;

import java.util.List;

import org.personalprojects.jobscheduler.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobDao extends JpaRepository<Job, Integer> {

    List<Job> findAllByOrderByJobIdAsc();
}
