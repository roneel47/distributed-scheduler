package com.scheduler.repository;

import com.scheduler.model.Worker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WorkerRepository extends JpaRepository<Worker, String> {

    List<Worker> findByStatus(String status);

    long countByStatus(String status);

    @Modifying
    @Transactional
    @Query("UPDATE Worker w SET w.status = 'OFFLINE', w.currentJobId = null WHERE w.lastHeartbeat < :threshold")
    int markStaleWorkersOffline(@Param("threshold") LocalDateTime threshold);

    @Modifying
    @Transactional
    @Query("UPDATE Worker w SET w.lastHeartbeat = :now WHERE w.id = :id")
    int updateHeartbeat(@Param("id") String id, @Param("now") LocalDateTime now);
}
