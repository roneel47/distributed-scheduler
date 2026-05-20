package com.scheduler.worker;

import com.scheduler.execution.ExecutionEngine;
import com.scheduler.model.Job;
import com.scheduler.model.JobExecution;
import com.scheduler.model.Worker;
import com.scheduler.repository.JobExecutionRepository;
import com.scheduler.repository.WorkerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;

/**
 * WorkerTask represents a single unit of work: one job to be executed by one worker.
 * This is submitted to the ThreadPoolExecutor. Each invocation handles the full lifecycle:
 *   QUEUED → RUNNING → (SUCCESS | FAILED | RETRYING)
 */
@Slf4j
public class WorkerTask implements Runnable {

    private final Job job;
    private final JobExecution execution;
    private final Worker worker;
    private final ExecutionEngine executionEngine;
    private final JobExecutionRepository executionRepository;
    private final WorkerRepository workerRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final RetryQueue retryQueue;

    public WorkerTask(
            Job job,
            JobExecution execution,
            Worker worker,
            ExecutionEngine executionEngine,
            JobExecutionRepository executionRepository,
            WorkerRepository workerRepository,
            SimpMessagingTemplate messagingTemplate,
            RetryQueue retryQueue) {
        this.job = job;
        this.execution = execution;
        this.worker = worker;
        this.executionEngine = executionEngine;
        this.executionRepository = executionRepository;
        this.workerRepository = workerRepository;
        this.messagingTemplate = messagingTemplate;
        this.retryQueue = retryQueue;
    }

    @Override
    public void run() {
        log.info("[{}] Starting job: {} (id={}, type={})",
                worker.getId(), job.getName(), job.getId(), job.getJobType());

        // ── Mark RUNNING ─────────────────────────────────────────────────────
        execution.setStatus("RUNNING");
        execution.setStartTime(LocalDateTime.now());
        workerRepository.findById(worker.getId()).ifPresent(w -> {
            w.setStatus("BUSY");
            w.setCurrentJobId(job.getId());
            workerRepository.save(w);
        });
        executionRepository.save(execution);
        broadcastUpdate("execution_update", execution);

        long startNano = System.nanoTime();
        try {
            // ── Execute job ──────────────────────────────────────────────────
            String result = executionEngine.execute(job.getJobType(), job.getPayload());

            long durationMs = (System.nanoTime() - startNano) / 1_000_000;

            // ── Mark SUCCESS ──────────────────────────────────────────────────
            execution.setStatus("SUCCESS");
            execution.setEndTime(LocalDateTime.now());
            execution.setDurationMs(durationMs);
            execution.setResult(result);

            workerRepository.findById(worker.getId()).ifPresent(w -> {
                w.setStatus("ONLINE");
                w.setCurrentJobId(null);
                w.setJobsProcessed(w.getJobsProcessed() + 1);
                workerRepository.save(w);
            });

            log.info("[{}] Job SUCCEEDED: {} in {}ms", worker.getId(), job.getName(), durationMs);

        } catch (Exception ex) {
            long durationMs = (System.nanoTime() - startNano) / 1_000_000;
            log.error("[{}] Job FAILED: {} - {}", worker.getId(), job.getName(), ex.getMessage());

            execution.setEndTime(LocalDateTime.now());
            execution.setDurationMs(durationMs);
            execution.setErrorMessage(ex.getMessage());

            int currentRetry = execution.getRetryCount();
            if (currentRetry < job.getMaxRetries()) {
                // ── Schedule RETRY ────────────────────────────────────────────
                execution.setStatus("RETRYING");
                execution.setRetryCount(currentRetry + 1);
                log.info("[{}] Scheduling retry {}/{} for job: {}",
                        worker.getId(), currentRetry + 1, job.getMaxRetries(), job.getName());
                retryQueue.enqueue(job, execution, job.getRetryDelayMs());
            } else {
                // ── Mark FAILED permanently ───────────────────────────────────
                execution.setStatus("FAILED");
                workerRepository.findById(worker.getId()).ifPresent(w -> {
                    w.setJobsFailed(w.getJobsFailed() + 1);
                    workerRepository.save(w);
                });
                log.warn("[{}] Job permanently FAILED after {} retries: {}",
                        worker.getId(), job.getMaxRetries(), job.getName());
            }

            workerRepository.findById(worker.getId()).ifPresent(w -> {
                w.setStatus("ONLINE");
                w.setCurrentJobId(null);
                workerRepository.save(w);
            });
        }

        executionRepository.save(execution);
        broadcastUpdate("execution_update", execution);
    }

    private void broadcastUpdate(String topic, Object payload) {
        try {
            messagingTemplate.convertAndSend("/topic/" + topic, payload);
        } catch (Exception e) {
            log.warn("WebSocket broadcast failed: {}", e.getMessage());
        }
    }
}
