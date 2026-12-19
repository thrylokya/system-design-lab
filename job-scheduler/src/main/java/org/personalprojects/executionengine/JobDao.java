package org.personalprojects.executionengine;

import java.util.List;

import org.personalprojects.executionengine.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobDao extends JpaRepository<Job, Integer> {

    List<Job> findAllByOrderByJobIdAsc();
}
