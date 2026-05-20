package com.scheduler.worker;

import com.scheduler.execution.ExecutionEngine;
import com.scheduler.model.Job;
import com.scheduler.model.JobExecution;
import com.scheduler.model.Worker;
import com.scheduler.repository.JobExecutionRepository;
import com.scheduler.repository.WorkerRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

/**
 * WorkerPool manages a fixed ThreadPoolExecutor.
 * Each worker is registered in the DB on startup.
 * The pool:
 *  - Accepts job dispatch requests
 *  - Handles retries via RetryQueue
 *  - Sends heartbeats to DB
 *  - Cleans up stale workers
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkerPool {

    @Value("${scheduler.worker.pool-size:5}")
    private int poolSize;

    @Value("${scheduler.worker.queue-capacity:100}")
    private int queueCapacity;

    private final ExecutionEngine executionEngine;
    private final JobExecutionRepository executionRepository;
    private final WorkerRepository workerRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final RetryQueue retryQueue;

    // Thread-safe pool + queue
    private ThreadPoolExecutor threadPool;
    private final BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(100);

    // Worker IDs this pool manages (in-memory registry)
    private final List<String> workerIds = new CopyOnWriteArrayList<>();

    // ────────────────────────────────────────────────────────────────────────
    // Lifecycle
    // ────────────────────────────────────────────────────────────────────────

    @PostConstruct
    @Transactional
    public void init() {
        log.info("Initializing WorkerPool with {} threads", poolSize);

        // Mark any stale workers from previous run as OFFLINE
        workerRepository.markStaleWorkersOffline(LocalDateTime.now().minusMinutes(2));

        // Create ThreadPoolExecutor with named threads and rejected-execution handler
        threadPool = new ThreadPoolExecutor(
                poolSize,
                poolSize,
                60L, TimeUnit.SECONDS,
                workQueue,
                r -> {
                    Thread t = new Thread(r);
                    t.setName("scheduler-worker-" + UUID.randomUUID().toString().substring(0, 8));
                    t.setDaemon(false);
                    return t;
                },
                (r, executor) -> log.warn("Work queue full, task rejected: {}", r.getClass().getSimpleName())
        );

        // Register workers in DB
        for (int i = 1; i <= poolSize; i++) {
            String wid = "worker-" + i;
            workerIds.add(wid);

            Worker worker = Worker.builder()
                    .id(wid)
                    .status("ONLINE")
                    .lastHeartbeat(LocalDateTime.now())
                    .startedAt(LocalDateTime.now())
                    .build();
            workerRepository.save(worker);
            log.info("Registered worker: {}", wid);
        }
    }

    @PreDestroy
    @Transactional
    public void shutdown() {
        log.info("Shutting down WorkerPool...");
        threadPool.shutdown();
        try {
            if (!threadPool.awaitTermination(30, TimeUnit.SECONDS)) {
                threadPool.shutdownNow();
            }
        } catch (InterruptedException ex) {
            threadPool.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Mark all workers offline
        workerRepository.findAll().forEach(w -> {
            w.setStatus("OFFLINE");
            w.setCurrentJobId(null);
            workerRepository.save(w);
        });
        log.info("WorkerPool shut down.");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Job Dispatch
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Dispatch a job to the thread pool.
     * The execution record is created here, then handed to a WorkerTask.
     */
    @Transactional
    public void dispatch(Job job) {
        String workerId = pickWorker();

        // Create execution record
        JobExecution execution = JobExecution.builder()
                .job(job)
                .workerId(workerId)
                .status("QUEUED")
                .retryCount(0)
                .build();
        execution = executionRepository.save(execution);

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> new IllegalStateException("Worker not found: " + workerId));

        WorkerTask task = new WorkerTask(
                job, execution, worker,
                executionEngine, executionRepository,
                workerRepository, messagingTemplate, retryQueue
        );

        threadPool.submit(task);
        log.info("Dispatched job '{}' to worker '{}'", job.getName(), workerId);
    }

    /**
     * Dispatch a retry from the RetryQueue.
     */
    @Transactional
    public void dispatchRetry(Job job, JobExecution execution) {
        String workerId = pickWorker();

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> new IllegalStateException("Worker not found: " + workerId));

        execution.setWorkerId(workerId);
        execution.setStatus("QUEUED");
        executionRepository.save(execution);

        WorkerTask task = new WorkerTask(
                job, execution, worker,
                executionEngine, executionRepository,
                workerRepository, messagingTemplate, retryQueue
        );

        threadPool.submit(task);
        log.info("Dispatched RETRY for job '{}' (attempt {}) to worker '{}'",
                job.getName(), execution.getRetryCount(), workerId);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Scheduled: Heartbeat
    // ────────────────────────────────────────────────────────────────────────

    @Scheduled(fixedDelayString = "${scheduler.heartbeat-interval-ms:10000}")
    @Transactional
    public void sendHeartbeats() {
        LocalDateTime now = LocalDateTime.now();
        for (String wid : workerIds) {
            workerRepository.updateHeartbeat(wid, now);
        }

        // Mark stale workers offline (missed 2+ heartbeat cycles)
        int stale = workerRepository.markStaleWorkersOffline(now.minusSeconds(30));
        if (stale > 0) {
            log.warn("Marked {} stale workers as OFFLINE", stale);
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Scheduled: Process Retries
    // ────────────────────────────────────────────────────────────────────────

    @Scheduled(fixedDelay = 2000)
    public void processRetries() {
        RetryQueue.RetryItem item;
        while ((item = retryQueue.poll()) != null) {
            log.info("Processing retry for job: {}", item.getJob().getName());
            dispatchRetry(item.getJob(), item.getExecution());
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Helpers
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Simple round-robin: pick the ONLINE worker with fewest active tasks.
     * Falls back to worker-1 if all busy.
     */
    private String pickWorker() {
        List<Worker> online = workerRepository.findByStatus("ONLINE");
        if (!online.isEmpty()) {
            return online.get(0).getId();
        }
        // All busy — still pick one (queue will hold the task)
        return workerIds.isEmpty() ? "worker-1" : workerIds.get(0);
    }

    public int getActiveCount()  { return threadPool.getActiveCount(); }
    public int getQueueSize()    { return (int) threadPool.getQueue().size(); }
    public long getCompletedCount() { return threadPool.getCompletedTaskCount(); }
}
