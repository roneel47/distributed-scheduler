package com.scheduler.dto;

import com.scheduler.model.Job;
import com.scheduler.model.JobExecution;
import com.scheduler.model.Worker;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * All DTOs for the REST API.
 * Using inner classes to keep the package tidy.
 */
public class Dtos {

    // ── Request DTOs ─────────────────────────────────────────────────────────

    @Data
    public static class JobRequest {
        private String name;
        private String jobType;       // SQL | API | SCRIPT
        private String cronExpression;
        private String payload;
        private String status;
        private int maxRetries;
        private int retryDelayMs;
        private int priority;
    }

    // ── Response DTOs ────────────────────────────────────────────────────────

    @Data
    @Builder
    public static class JobResponse {
        private Long id;
        private String name;
        private String jobType;
        private String cronExpression;
        private String payload;
        private String status;
        private int maxRetries;
        private int retryDelayMs;
        private int priority;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public static JobResponse from(Job job) {
            return JobResponse.builder()
                    .id(job.getId())
                    .name(job.getName())
                    .jobType(job.getJobType())
                    .cronExpression(job.getCronExpression())
                    .payload(job.getPayload())
                    .status(job.getStatus())
                    .maxRetries(job.getMaxRetries())
                    .retryDelayMs(job.getRetryDelayMs())
                    .priority(job.getPriority())
                    .createdAt(job.getCreatedAt())
                    .updatedAt(job.getUpdatedAt())
                    .build();
        }
    }

    @Data
    @Builder
    public static class ExecutionResponse {
        private Long id;
        private Long jobId;
        private String jobName;
        private String workerId;
        private String status;
        private int retryCount;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Long durationMs;
        private String result;
        private String errorMessage;
        private LocalDateTime createdAt;

        public static ExecutionResponse from(JobExecution exec) {
            return ExecutionResponse.builder()
                    .id(exec.getId())
                    .jobId(exec.getJob().getId())
                    .jobName(exec.getJob().getName())
                    .workerId(exec.getWorkerId())
                    .status(exec.getStatus())
                    .retryCount(exec.getRetryCount())
                    .startTime(exec.getStartTime())
                    .endTime(exec.getEndTime())
                    .durationMs(exec.getDurationMs())
                    .result(exec.getResult())
                    .errorMessage(exec.getErrorMessage())
                    .createdAt(exec.getCreatedAt())
                    .build();
        }
    }

    @Data
    @Builder
    public static class WorkerResponse {
        private String id;
        private String status;
        private Long currentJobId;
        private int jobsProcessed;
        private int jobsFailed;
        private LocalDateTime lastHeartbeat;
        private LocalDateTime startedAt;

        public static WorkerResponse from(Worker w) {
            return WorkerResponse.builder()
                    .id(w.getId())
                    .status(w.getStatus())
                    .currentJobId(w.getCurrentJobId())
                    .jobsProcessed(w.getJobsProcessed())
                    .jobsFailed(w.getJobsFailed())
                    .lastHeartbeat(w.getLastHeartbeat())
                    .startedAt(w.getStartedAt())
                    .build();
        }
    }

    @Data
    @Builder
    public static class DashboardStats {
        private long totalJobs;
        private long activeJobs;
        private long inactiveJobs;
        private long totalExecutions;
        private long runningExecutions;
        private long successExecutions;
        private long failedExecutions;
        private long onlineWorkers;
        private long offlineWorkers;
        private long busyWorkers;
        private List<ExecutionResponse> recentExecutions;
    }

    @Data
    @Builder
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;

        public static <T> ApiResponse<T> ok(T data) {
            return ApiResponse.<T>builder().success(true).data(data).build();
        }

        public static <T> ApiResponse<T> ok(String message, T data) {
            return ApiResponse.<T>builder().success(true).message(message).data(data).build();
        }

        public static <T> ApiResponse<T> error(String message) {
            return ApiResponse.<T>builder().success(false).message(message).build();
        }
    }
}
