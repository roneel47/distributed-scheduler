package com.scheduler.repository;

import com.scheduler.model.JobExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobExecutionRepository extends JpaRepository<JobExecution, Long> {

    Page<JobExecution> findByJobIdOrderByCreatedAtDesc(Long jobId, Pageable pageable);

    Page<JobExecution> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<JobExecution> findByStatusIn(List<String> statuses);

    long countByStatus(String status);

    @Query("SELECT je FROM JobExecution je WHERE je.job.id = :jobId AND je.status = 'FAILED' AND je.retryCount < je.job.maxRetries")
    List<JobExecution> findRetryableExecutions(@Param("jobId") Long jobId);

    @Query("SELECT COUNT(je) FROM JobExecution je WHERE je.status = :status")
    long countExecutionsByStatus(@Param("status") String status);

    @Query("""
        SELECT je FROM JobExecution je
        JOIN FETCH je.job
        ORDER BY je.createdAt DESC
        """)
    List<JobExecution> findRecentWithJob(Pageable pageable);
}
