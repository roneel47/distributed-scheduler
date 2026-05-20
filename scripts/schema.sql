-- ============================================================
-- Distributed Job Scheduling System - Full Database Schema
-- ============================================================

CREATE DATABASE IF NOT EXISTS job_scheduler;
\c job_scheduler;

-- Drop tables if re-running
DROP TABLE IF EXISTS job_executions CASCADE;
DROP TABLE IF EXISTS workers CASCADE;
DROP TABLE IF EXISTS jobs CASCADE;

-- ============================================================
-- TABLE: jobs
-- ============================================================
CREATE TABLE jobs (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    job_type        VARCHAR(50)  NOT NULL CHECK (job_type IN ('SQL', 'API', 'SCRIPT')),
    cron_expression VARCHAR(100) NOT NULL,
    payload         TEXT,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    max_retries     INT          NOT NULL DEFAULT 3,
    retry_delay_ms  INT          NOT NULL DEFAULT 5000,
    priority        INT          NOT NULL DEFAULT 5 CHECK (priority BETWEEN 1 AND 10),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE: job_executions
-- ============================================================
CREATE TABLE job_executions (
    id            BIGSERIAL PRIMARY KEY,
    job_id        BIGINT       NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    worker_id     VARCHAR(100) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED','RUNNING','SUCCESS','FAILED','RETRYING')),
    retry_count   INT          NOT NULL DEFAULT 0,
    start_time    TIMESTAMP,
    end_time      TIMESTAMP,
    duration_ms   BIGINT,
    result        TEXT,
    error_message TEXT,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE: workers
-- ============================================================
CREATE TABLE workers (
    id             VARCHAR(100) PRIMARY KEY,
    status         VARCHAR(20)  NOT NULL DEFAULT 'ONLINE' CHECK (status IN ('ONLINE','OFFLINE','BUSY')),
    current_job_id BIGINT        REFERENCES jobs(id),
    jobs_processed INT          NOT NULL DEFAULT 0,
    jobs_failed    INT          NOT NULL DEFAULT 0,
    last_heartbeat TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- INDEXES for performance
-- ============================================================
CREATE INDEX idx_jobs_status ON jobs(status);
CREATE INDEX idx_executions_job_id ON job_executions(job_id);
CREATE INDEX idx_executions_status ON job_executions(status);
CREATE INDEX idx_executions_created_at ON job_executions(created_at DESC);
CREATE INDEX idx_workers_status ON workers(status);

-- ============================================================
-- SAMPLE DATA
-- ============================================================

-- Sample Jobs
INSERT INTO jobs (name, job_type, cron_expression, payload, status, max_retries, priority) VALUES
(
    'Health Check API',
    'API',
    '*/10 * * * * ?',
    '{"url":"https://httpbin.org/get","method":"GET","headers":{"Accept":"application/json"}}',
    'ACTIVE',
    3,
    8
),
(
    'DB Row Count Report',
    'SQL',
    '*/15 * * * * ?',
    '{"query":"SELECT COUNT(*) AS total_jobs FROM jobs; SELECT COUNT(*) AS total_executions FROM job_executions;"}',
    'ACTIVE',
    2,
    5
),
(
    'System Diagnostics Script',
    'SCRIPT',
    '*/20 * * * * ?',
    '{"command":"echo ''System OK - $(date)'' && echo ''Workers: 5'' && echo ''Queue Depth: 0''"}',
    'ACTIVE',
    3,
    7
),
(
    'Post API Test',
    'API',
    '*/30 * * * * ?',
    '{"url":"https://httpbin.org/post","method":"POST","body":{"event":"job_check","timestamp":"AUTO"},"headers":{"Content-Type":"application/json"}}',
    'ACTIVE',
    3,
    6
),
(
    'Worker Heartbeat Check',
    'SQL',
    '*/25 * * * * ?',
    '{"query":"SELECT id, status, last_heartbeat FROM workers WHERE status = ''ONLINE'';"}',
    'ACTIVE',
    1,
    9
),
(
    'Inactive Cleanup Job',
    'SQL',
    '0 0 * * * *',
    '{"query":"DELETE FROM job_executions WHERE created_at < NOW() - INTERVAL ''7 days'' AND status = ''SUCCESS'';"}',
    'INACTIVE',
    1,
    3
);
