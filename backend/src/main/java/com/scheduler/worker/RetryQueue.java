package com.scheduler.worker;

import com.scheduler.model.Job;
import com.scheduler.model.JobExecution;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

/**
 * RetryQueue holds failed job executions to be retried after their configured delay.
 * Uses Java's DelayQueue so items become available only after their delay expires.
 * Thread-safe by design.
 */
@Slf4j
@Component
public class RetryQueue {

    private final DelayQueue<RetryItem> queue = new DelayQueue<>();

    public void enqueue(Job job, JobExecution execution, long delayMs) {
        log.info("Queuing retry for job {} in {}ms (attempt {})",
                job.getName(), delayMs, execution.getRetryCount());
        queue.put(new RetryItem(job, execution, delayMs));
    }

    /**
     * Poll for an item that is ready for retry. Returns null if none available.
     */
    public RetryItem poll() {
        return queue.poll();
    }

    public int size() {
        return queue.size();
    }

    // ────────────────────────────────────────────────────────────────────────
    // Inner: RetryItem — a Delayed wrapper around a job+execution pair
    // ────────────────────────────────────────────────────────────────────────

    public static class RetryItem implements Delayed {

        private final Job job;
        private final JobExecution execution;
        private final long readyAtNano;

        public RetryItem(Job job, JobExecution execution, long delayMs) {
            this.job = job;
            this.execution = execution;
            this.readyAtNano = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(delayMs);
        }

        public Job getJob() { return job; }
        public JobExecution getExecution() { return execution; }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(readyAtNano - System.nanoTime(), TimeUnit.NANOSECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            return Long.compare(this.getDelay(TimeUnit.NANOSECONDS),
                                other.getDelay(TimeUnit.NANOSECONDS));
        }
    }
}
