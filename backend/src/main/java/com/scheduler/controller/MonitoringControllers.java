package com.scheduler.controller;

import com.scheduler.dto.Dtos.*;
import com.scheduler.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// ── Execution Controller ──────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/executions")
@RequiredArgsConstructor
class ExecutionController {

    private final JobService jobService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ExecutionResponse>>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getExecutions(page, size)));
    }
}

// ── Worker Controller ─────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/workers")
@RequiredArgsConstructor
class WorkerController {

    private final JobService jobService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<WorkerResponse>>> getAllWorkers() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getAllWorkers()));
    }
}

// ── Dashboard Controller ──────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
class DashboardController {

    private final JobService jobService;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStats>> getStats() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getDashboardStats()));
    }
}
