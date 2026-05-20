package com.scheduler.repository;

import com.scheduler.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByStatus(String status);

    @Query("SELECT j FROM Job j WHERE j.status = 'ACTIVE' ORDER BY j.priority DESC")
    List<Job> findAllActiveJobsByPriority();

    long countByStatus(String status);
}
