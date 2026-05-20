package com.scheduler.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "workers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Worker {

    @Id
    private String id;

    @Column(nullable = false)
    @Builder.Default
    private String status = "ONLINE"; // ONLINE | OFFLINE | BUSY

    @Column(name = "current_job_id")
    private Long currentJobId;

    @Column(name = "jobs_processed", nullable = false)
    @Builder.Default
    private int jobsProcessed = 0;

    @Column(name = "jobs_failed", nullable = false)
    @Builder.Default
    private int jobsFailed = 0;

    @Column(name = "last_heartbeat", nullable = false)
    private LocalDateTime lastHeartbeat;

    @Column(name = "started_at", nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @PrePersist
    protected void onCreate() {
        startedAt = LocalDateTime.now();
        lastHeartbeat = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        lastHeartbeat = LocalDateTime.now();
    }
}
