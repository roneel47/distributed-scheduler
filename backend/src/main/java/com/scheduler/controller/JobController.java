package com.scheduler.controller;

import com.scheduler.dto.Dtos.*;
import com.scheduler.service.JobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    // ── GET /api/jobs ─────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<ApiResponse<List<JobResponse>>> getAllJobs() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getAllJobs()));
    }

    // ── GET /api/jobs/{id} ────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobResponse>> getJobById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJobById(id)));
    }

    // ── POST /api/jobs ────────────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<ApiResponse<JobResponse>> createJob(@RequestBody JobRequest req) {
        JobResponse created = jobService.createJob(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job created successfully", created));
    }

    // ── PUT /api/jobs/{id} ────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<JobResponse>> updateJob(
            @PathVariable Long id,
            @RequestBody JobRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Job updated", jobService.updateJob(id, req)));
    }

    // ── DELETE /api/jobs/{id} ─────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.ok(ApiResponse.ok("Job deleted", null));
    }

    // ── PUT /api/jobs/{id}/toggle ─────────────────────────────────────────────
    @PutMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse<JobResponse>> toggleStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.toggleJobStatus(id)));
    }

    // ── POST /api/jobs/{id}/trigger ───────────────────────────────────────────
    @PostMapping("/{id}/trigger")
    public ResponseEntity<ApiResponse<ExecutionResponse>> triggerNow(@PathVariable Long id) {
        ExecutionResponse exec = jobService.triggerJobNow(id);
        return ResponseEntity.ok(ApiResponse.ok("Job triggered", exec));
    }

    // ── GET /api/jobs/{id}/executions ─────────────────────────────────────────
    @GetMapping("/{id}/executions")
    public ResponseEntity<ApiResponse<Page<ExecutionResponse>>> getJobExecutions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getExecutionsByJob(id, page, size)));
    }

    // ── Exception Handling ────────────────────────────────────────────────────
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleInternalError(Exception e) {
        log.error("Unhandled exception in JobController", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Internal server error: " + e.getMessage()));
    }
}
