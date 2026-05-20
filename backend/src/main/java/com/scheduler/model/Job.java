package com.scheduler.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "jobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Job name is required")
    @Column(nullable = false)
    private String name;

    @NotBlank(message = "Job type is required")
    @Column(name = "job_type", nullable = false)
    private String jobType; // SQL | API | SCRIPT

    @NotBlank(message = "Cron expression is required")
    @Column(name = "cron_expression", nullable = false)
    private String cronExpression;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Column(nullable = false)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE | INACTIVE

    @Column(name = "max_retries", nullable = false)
    @Builder.Default
    private int maxRetries = 3;

    @Column(name = "retry_delay_ms", nullable = false)
    @Builder.Default
    private int retryDelayMs = 5000;

    @Column(nullable = false)
    @Builder.Default
    private int priority = 5; // 1 (lowest) - 10 (highest)

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
}
