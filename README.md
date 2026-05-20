# 🚀 Distributed Job Scheduling & Real-Time Monitoring System
**VTU Final Year Major Project**

---

## 📁 Full Project Structure

```
distributed-scheduler/
│
├── backend/                              ← Spring Boot application
│   ├── pom.xml                           ← Maven dependencies
│   └── src/main/
│       ├── java/com/scheduler/
│       │   ├── DistributedSchedulerApplication.java   ← Entry point
│       │   ├── config/
│       │   │   └── WebSocketConfig.java               ← WS + CORS config
│       │   ├── controller/
│       │   │   ├── JobController.java                 ← Job CRUD REST API
│       │   │   └── MonitoringControllers.java         ← Execution/Worker/Dashboard APIs
│       │   ├── dto/
│       │   │   └── Dtos.java                          ← All request/response DTOs
│       │   ├── execution/
│       │   │   └── ExecutionEngine.java               ← SQL/API/Script executor
│       │   ├── model/
│       │   │   ├── Job.java                           ← Jobs JPA entity
│       │   │   ├── JobExecution.java                  ← Executions JPA entity
│       │   │   └── Worker.java                        ← Workers JPA entity
│       │   ├── repository/
│       │   │   ├── JobRepository.java
│       │   │   ├── JobExecutionRepository.java
│       │   │   └── WorkerRepository.java
│       │   ├── scheduler/
│       │   │   └── JobScheduler.java                  ← Cron-based polling scheduler
│       │   ├── service/
│       │   │   └── JobService.java                    ← Business logic layer
│       │   └── worker/
│       │       ├── WorkerPool.java                    ← ThreadPoolExecutor manager
│       │       ├── WorkerTask.java                    ← Per-job Runnable
│       │       └── RetryQueue.java                    ← DelayQueue-based retry
│       └── resources/
│           └── application.properties
│
├── frontend/                             ← React dashboard
│   ├── package.json
│   ├── tailwind.config.js
│   ├── public/index.html
│   └── src/
│       ├── App.js                        ← Router + layout
│       ├── index.js / index.css
│       ├── components/
│       │   ├── Sidebar.jsx               ← Navigation sidebar
│       │   ├── StatusBadge.jsx           ← Colored status pill
│       │   └── JobFormModal.jsx          ← Create/edit job dialog
│       ├── hooks/
│       │   ├── useWebSocket.js           ← STOMP/SockJS live updates
│       │   └── usePolling.js             ← Polling fallback
│       ├── pages/
│       │   ├── Dashboard.jsx             ← System stats overview
│       │   ├── Jobs.jsx                  ← Job CRUD table
│       │   ├── Executions.jsx            ← Execution log viewer
│       │   └── Workers.jsx               ← Worker status cards
│       └── utils/
│           └── api.js                    ← Axios API client
│
└── scripts/
    └── schema.sql                        ← Full PostgreSQL schema + sample data
```

---

## ⚙️ Setup Instructions

### Step 1 — Install Prerequisites

- **Java 17+** → https://adoptium.net
- **Maven 3.9+** → https://maven.apache.org
- **PostgreSQL 15+** → https://postgresql.org/download
- **Node.js 18+** → https://nodejs.org

---

### Step 2 — Setup PostgreSQL

```bash
# Start PostgreSQL (Linux/macOS)
sudo service postgresql start   # Linux
brew services start postgresql  # macOS

# Log in as postgres
psql -U postgres

# Create database and run schema
CREATE DATABASE job_scheduler;
\q

# Load schema + sample data
psql -U postgres -d job_scheduler -f scripts/schema.sql
```

**Default credentials used in application.properties:**
- Host: `localhost:5432`
- DB: `job_scheduler`
- User: `postgres`
- Password: `postgres`

Change these in `backend/src/main/resources/application.properties` if different.

---

### Step 3 — Run the Backend

```bash
cd backend
mvn clean install -DskipTests
mvn spring-boot:run
```

Backend starts at: **http://localhost:8080**

You will see in console:
```
Registering worker: worker-1
Registering worker: worker-2
... (5 workers total)
Scheduler tick: checking N active jobs
```

---

### Step 4 — Run the Frontend

```bash
cd frontend
npm install
npm start
```

Dashboard opens at: **http://localhost:3000**

---

## 🔌 Full REST API Reference

### Jobs

| Method | Endpoint                     | Description                  |
|--------|------------------------------|------------------------------|
| GET    | /api/jobs                    | List all jobs                |
| GET    | /api/jobs/{id}               | Get job by id                |
| POST   | /api/jobs                    | Create a new job             |
| PUT    | /api/jobs/{id}               | Update a job                 |
| DELETE | /api/jobs/{id}               | Delete a job + its logs      |
| PUT    | /api/jobs/{id}/toggle        | Toggle ACTIVE/INACTIVE       |
| POST   | /api/jobs/{id}/trigger       | Run job immediately          |
| GET    | /api/jobs/{id}/executions    | Get execution history by job |

### Executions

| Method | Endpoint                     | Description          |
|--------|------------------------------|----------------------|
| GET    | /api/executions?page=0&size=50 | Get all executions |

### Workers

| Method | Endpoint        | Description         |
|--------|-----------------|---------------------|
| GET    | /api/workers    | List all workers    |

### Dashboard

| Method | Endpoint              | Description           |
|--------|-----------------------|-----------------------|
| GET    | /api/dashboard/stats  | System-wide counters  |

---

## 📬 Sample API Calls (Postman / curl)

### Create an API Job
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Health Check",
    "jobType": "API",
    "cronExpression": "*/10 * * * * *",
    "payload": "{\"url\":\"https://httpbin.org/get\",\"method\":\"GET\"}",
    "status": "ACTIVE",
    "maxRetries": 3,
    "retryDelayMs": 5000,
    "priority": 8
  }'
```

### Create a SQL Job
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "name": "DB Stats",
    "jobType": "SQL",
    "cronExpression": "*/15 * * * * *",
    "payload": "{\"query\":\"SELECT COUNT(*) FROM jobs;\"}",
    "status": "ACTIVE",
    "maxRetries": 2,
    "priority": 5
  }'
```

### Trigger a Job Immediately
```bash
curl -X POST http://localhost:8080/api/jobs/1/trigger
```

### Get Dashboard Stats
```bash
curl http://localhost:8080/api/dashboard/stats
```

### List All Workers
```bash
curl http://localhost:8080/api/workers
```

---

## 🎬 Demo Walkthrough (For Viva)

### Setup Phase
1. Show `schema.sql` — explain the 3 tables and relationships
2. Open the backend console — point out worker registration logs
3. Open **http://localhost:3000** — live dashboard

### Demo Phase

**Step 1 – Dashboard Overview**
- Show the stats: total jobs, workers online, running executions
- Explain the live polling + WebSocket update badges

**Step 2 – Create a Job (live)**
- Click "New Job" → fill in an API job with cron `*/10 * * * * *`
- Hit save → job appears in table immediately

**Step 3 – Manual Trigger**
- Click the ⚡ lightning icon on any job
- Switch to Executions tab — watch the new execution appear as QUEUED → RUNNING → SUCCESS

**Step 4 – Workers Tab**
- Show 5 workers, explain ThreadPoolExecutor
- Point to "Jobs Done" counters increasing in real time

**Step 5 – Failure & Retry Demo**
- Create an API job pointing to `https://invalid.nonexistent.url`
- Wait for execution → shows FAILED, then RETRYING
- Show retry_count incrementing in Executions table
- After max retries → shows FAILED permanently

**Step 6 – DB Inspection**
```sql
SELECT * FROM workers;
SELECT * FROM job_executions ORDER BY created_at DESC LIMIT 10;
```

---

## 🧠 Viva Questions & Answers

**Q: Why ThreadPoolExecutor over creating raw threads?**
A: ThreadPoolExecutor reuses threads, controls concurrency, prevents thread explosion, and provides monitoring APIs like `getActiveCount()`, `getCompletedTaskCount()`.

**Q: Why DelayQueue for retries?**
A: `DelayQueue` is a thread-safe, blocking priority queue that holds items until their delay expires. Items are not visible until they're ready, making retry scheduling trivial without a cron loop.

**Q: Why Quartz CronExpression?**
A: Quartz's `CronExpression` supports 6-field crons (including seconds) unlike standard Java schedulers. We only use the parser, not the full Quartz engine, keeping it lightweight.

**Q: How does real-time updating work?**
A: Backend broadcasts via STOMP WebSocket on `/topic/execution_update` after each job status change. Frontend subscribes using SockJS/STOMP and refreshes the relevant view. Polling (every 4-5s) acts as a fallback.

**Q: How are DB connections managed safely?**
A: HikariCP connection pool (bundled with Spring Boot) with configured min/max pool size, leak detection, and timeout settings. All JDBC calls use try-with-resources to guarantee connection return.

**Q: What happens if a worker crashes?**
A: The heartbeat scheduler marks workers OFFLINE if `last_heartbeat` is older than 30s. The job's execution record remains in RUNNING/FAILED state, and on next cron tick the scheduler dispatches a fresh execution to an available worker.

---

## 🏁 Tech Stack Summary

| Layer         | Technology                                   |
|---------------|----------------------------------------------|
| Backend       | Java 17, Spring Boot 3.2                     |
| Scheduler     | Quartz CronExpression + @Scheduled           |
| Concurrency   | ThreadPoolExecutor, BlockingQueue, DelayQueue |
| Database      | PostgreSQL 15 + HikariCP                     |
| ORM           | Spring Data JPA + Hibernate                  |
| Real-time     | Spring WebSocket (STOMP + SockJS)            |
| HTTP Client   | Apache HttpClient 5                          |
| Frontend      | React 18 + Tailwind CSS                      |
| Build         | Maven (backend), npm (frontend)              |
