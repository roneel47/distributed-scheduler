package com.scheduler.service;

import com.scheduler.dto.Dtos.*;
import com.scheduler.model.Job;
import com.scheduler.model.JobExecution;
import com.scheduler.repository.JobExecutionRepository;
import com.scheduler.repository.JobRepository;
import com.scheduler.repository.WorkerRepository;
import com.scheduler.worker.WorkerPool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronExpression;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;
    private final JobExecutionRepository executionRepository;
    private final WorkerRepository workerRepository;
    private final WorkerPool workerPool;

    // ── Jobs ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<JobResponse> getAllJobs() {
        return jobRepository.findAll().stream()
                .map(JobResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public JobResponse getJobById(Long id) {
        return jobRepository.findById(id)
                .map(JobResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));
    }

    @Transactional
    public JobResponse createJob(JobRequest req) {
        validateCronExpression(req.getCronExpression());
        validateJobType(req.getJobType());

        Job job = Job.builder()
                .name(req.getName())
                .jobType(req.getJobType().toUpperCase())
                .cronExpression(req.getCronExpression())
                .payload(req.getPayload())
                .status(req.getStatus() != null ? req.getStatus() : "ACTIVE")
                .maxRetries(req.getMaxRetries() > 0 ? req.getMaxRetries() : 3)
                .retryDelayMs(req.getRetryDelayMs() > 0 ? req.getRetryDelayMs() : 5000)
                .priority(req.getPriority() >= 1 && req.getPriority() <= 10 ? req.getPriority() : 5)
                .build();

        job = jobRepository.save(job);
        log.info("Created job: {} (id={})", job.getName(), job.getId());
        return JobResponse.from(job);
    }

    @Transactional
    public JobResponse updateJob(Long id, JobRequest req) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));

        if (req.getName() != null)           job.setName(req.getName());
        if (req.getJobType() != null)        job.setJobType(req.getJobType().toUpperCase());
        if (req.getCronExpression() != null) {
            validateCronExpression(req.getCronExpression());
            job.setCronExpression(req.getCronExpression());
        }
        if (req.getPayload() != null)        job.setPayload(req.getPayload());
        if (req.getStatus() != null)         job.setStatus(req.getStatus());
        if (req.getMaxRetries() > 0)         job.setMaxRetries(req.getMaxRetries());
        if (req.getRetryDelayMs() > 0)       job.setRetryDelayMs(req.getRetryDelayMs());
        if (req.getPriority() >= 1)          job.setPriority(req.getPriority());

        job = jobRepository.save(job);
        log.info("Updated job: {}", job.getId());
        return JobResponse.from(job);
    }

    @Transactional
    public void deleteJob(Long id) {
        if (!jobRepository.existsById(id)) {
            throw new IllegalArgumentException("Job not found: " + id);
        }
        jobRepository.deleteById(id);
        log.info("Deleted job: {}", id);
    }

    @Transactional
    public JobResponse toggleJobStatus(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));

        job.setStatus("ACTIVE".equals(job.getStatus()) ? "INACTIVE" : "ACTIVE");
        job = jobRepository.save(job);
        log.info("Toggled job {} to {}", id, job.getStatus());
        return JobResponse.from(job);
    }

    /**
     * Manually trigger a job immediately (ignores cron schedule).
     */
    @Transactional
    public ExecutionResponse triggerJobNow(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));

        workerPool.dispatch(job);
        log.info("Manually triggered job: {}", job.getName());

        // Return most recent execution (just created)
        Page<JobExecution> page = executionRepository.findByJobIdOrderByCreatedAtDesc(
                id, PageRequest.of(0, 1));

        return page.isEmpty()
                ? null
                : ExecutionResponse.from(page.getContent().get(0));
    }

    // ── Executions ───────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<ExecutionResponse> getExecutions(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return executionRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(ExecutionResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ExecutionResponse> getExecutionsByJob(Long jobId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return executionRepository.findByJobIdOrderByCreatedAtDesc(jobId, pageable)
                .map(ExecutionResponse::from);
    }

    // ── Workers ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<WorkerResponse> getAllWorkers() {
        return workerRepository.findAll().stream()
                .map(WorkerResponse::from)
                .collect(Collectors.toList());
    }

    // ── Dashboard ────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {
        List<ExecutionResponse> recent = executionRepository
                .findRecentWithJob(PageRequest.of(0, 10))
                .stream()
                .map(ExecutionResponse::from)
                .collect(Collectors.toList());

        return DashboardStats.builder()
                .totalJobs(jobRepository.count())
                .activeJobs(jobRepository.countByStatus("ACTIVE"))
                .inactiveJobs(jobRepository.countByStatus("INACTIVE"))
                .totalExecutions(executionRepository.count())
                .runningExecutions(executionRepository.countByStatus("RUNNING"))
                .successExecutions(executionRepository.countByStatus("SUCCESS"))
                .failedExecutions(executionRepository.countByStatus("FAILED"))
                .onlineWorkers(workerRepository.countByStatus("ONLINE"))
                .offlineWorkers(workerRepository.countByStatus("OFFLINE"))
                .busyWorkers(workerRepository.countByStatus("BUSY"))
                .recentExecutions(recent)
                .build();
    }

    // ── Validation ───────────────────────────────────────────────────────────

    private void validateCronExpression(String cron) {
        try {
            new CronExpression(cron);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid cron expression: " + cron + " - " + e.getMessage());
        }
    }

    private void validateJobType(String jobType) {
        if (!List.of("SQL", "API", "SCRIPT").contains(jobType.toUpperCase())) {
            throw new IllegalArgumentException("Invalid job type: " + jobType + ". Must be SQL, API, or SCRIPT");
        }
    }
}
