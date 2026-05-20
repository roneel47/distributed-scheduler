package com.scheduler.scheduler;

import com.scheduler.model.Job;
import com.scheduler.repository.JobRepository;
import com.scheduler.worker.WorkerPool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronExpression;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JobScheduler polls the DB for active jobs and evaluates their cron expressions.
 * When a job is due, it dispatches it to the WorkerPool.
 *
 * Uses Quartz CronExpression for full cron support (including seconds).
 * Tracks lastFiredTime per job in-memory to avoid duplicate firings.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JobScheduler {

    @Value("${scheduler.poll-interval-ms:5000}")
    private long pollIntervalMs;

    private final JobRepository jobRepository;
    private final WorkerPool workerPool;

    // Track when each job was last dispatched (job_id → last fired timestamp)
    private final Map<Long, Long> lastFiredMap = new ConcurrentHashMap<>();

    /**
     * Main scheduling loop. Runs every 5 seconds (configurable).
     * For each active job, checks if cron expression is due and dispatches.
     */
    @Scheduled(fixedDelayString = "${scheduler.poll-interval-ms:5000}")
    public void schedulerTick() {
        List<Job> activeJobs = jobRepository.findAllActiveJobsByPriority();

        if (activeJobs.isEmpty()) {
            log.debug("No active jobs found.");
            return;
        }

        long now = System.currentTimeMillis();
        log.debug("Scheduler tick: checking {} active jobs", activeJobs.size());

        for (Job job : activeJobs) {
            try {
                if (isDue(job, now)) {
                    log.info("Job is due: {} (cron={})", job.getName(), job.getCronExpression());
                    lastFiredMap.put(job.getId(), now);
                    workerPool.dispatch(job);
                }
            } catch (Exception e) {
                log.error("Error evaluating job '{}': {}", job.getName(), e.getMessage());
            }
        }
    }

    /**
     * Determines if a job is due to fire based on its cron expression.
     * A job is "due" if the cron expression would have fired between the last check and now.
     */
    private boolean isDue(Job job, long nowMs) {
        String cron = job.getCronExpression();

        try {
            CronExpression cronExpr = new CronExpression(cron);

            long lastFiredMs = lastFiredMap.getOrDefault(job.getId(), 0L);
            Date afterDate = new Date(lastFiredMs == 0 ? nowMs - pollIntervalMs - 1000 : lastFiredMs);

            // Get the next fire time after the last checked point
            Date nextFireTime = cronExpr.getNextValidTimeAfter(afterDate);

            if (nextFireTime == null) {
                return false;
            }

            // Fire if the next time is at or before now
            return nextFireTime.getTime() <= nowMs;

        } catch (ParseException e) {
            log.error("Invalid cron expression for job '{}': {} - {}", job.getName(), cron, e.getMessage());
            return false;
        }
    }

    /**
     * Expose stats for monitoring.
     */
    public int getTrackedJobCount() {
        return lastFiredMap.size();
    }

    /**
     * Force-clear a job's last-fired state (useful for testing).
     */
    public void resetJob(Long jobId) {
        lastFiredMap.remove(jobId);
    }
}
