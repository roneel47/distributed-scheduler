package com.scheduler.execution;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.*;

/**
 * ExecutionEngine handles the actual execution of jobs by type:
 *   - SQL: runs queries against the PostgreSQL DB
 *   - API: makes HTTP GET or POST calls
 *   - SCRIPT: simulates shell script execution
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutionEngine {

    private final DataSource dataSource;
    private final ObjectMapper objectMapper;

    /**
     * Entry point for all job executions.
     * @param jobType  SQL | API | SCRIPT
     * @param payload  JSON string with execution parameters
     * @return         String result of the execution
     * @throws Exception on any execution failure
     */
    public String execute(String jobType, String payload) throws Exception {
        return switch (jobType.toUpperCase()) {
            case "SQL"    -> executeSql(payload);
            case "API"    -> executeApi(payload);
            case "SCRIPT" -> executeScript(payload);
            default       -> throw new IllegalArgumentException("Unknown job type: " + jobType);
        };
    }

    // ────────────────────────────────────────────────────────────────────────
    // SQL Execution
    // ────────────────────────────────────────────────────────────────────────

    private String executeSql(String payload) throws Exception {
        JsonNode node = objectMapper.readTree(payload);
        String query = node.get("query").asText();

        StringBuilder result = new StringBuilder();

        // Use try-with-resources for leak-free JDBC
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            // Support semicolon-separated multiple statements
            String[] queries = query.split(";");
            for (String q : queries) {
                q = q.trim();
                if (q.isEmpty()) continue;

                boolean hasResultSet = stmt.execute(q);
                if (hasResultSet) {
                    try (ResultSet rs = stmt.getResultSet()) {
                        result.append(resultSetToString(rs)).append("\n");
                    }
                } else {
                    result.append("Rows affected: ").append(stmt.getUpdateCount()).append("\n");
                }
            }
        }

        String out = result.toString().trim();
        log.debug("SQL execution result: {}", out);
        return out.isEmpty() ? "No results returned" : out;
    }

    private String resultSetToString(ResultSet rs) throws Exception {
        ResultSetMetaData meta = rs.getMetaData();
        int cols = meta.getColumnCount();

        List<Map<String, Object>> rows = new ArrayList<>();
        while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= cols; i++) {
                row.put(meta.getColumnName(i), rs.getObject(i));
            }
            rows.add(row);
        }

        if (rows.isEmpty()) return "Empty result set";
        return objectMapper.writeValueAsString(rows);
    }

    // ────────────────────────────────────────────────────────────────────────
    // API Execution
    // ────────────────────────────────────────────────────────────────────────

    private String executeApi(String payload) throws Exception {
        JsonNode node = objectMapper.readTree(payload);
        String url    = node.get("url").asText();
        String method = node.has("method") ? node.get("method").asText().toUpperCase() : "GET";

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            if ("POST".equals(method)) {
                HttpPost post = new HttpPost(url);
                post.setHeader("Content-Type", "application/json");

                // Set custom headers if provided
                if (node.has("headers")) {
                    node.get("headers").fields().forEachRemaining(e ->
                            post.setHeader(e.getKey(), e.getValue().asText()));
                }

                if (node.has("body")) {
                    String bodyJson = objectMapper.writeValueAsString(node.get("body"));
                    post.setEntity(new StringEntity(bodyJson));
                }

                return httpClient.execute(post, response -> {
                    int statusCode = response.getCode();
                    String body = EntityUtils.toString(response.getEntity());
                    return "HTTP " + statusCode + " | " + truncate(body, 500);
                });

            } else { // Default GET
                HttpGet get = new HttpGet(url);
                if (node.has("headers")) {
                    node.get("headers").fields().forEachRemaining(e ->
                            get.setHeader(e.getKey(), e.getValue().asText()));
                }

                return httpClient.execute(get, response -> {
                    int statusCode = response.getCode();
                    String body = EntityUtils.toString(response.getEntity());
                    return "HTTP " + statusCode + " | " + truncate(body, 500);
                });
            }
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Script Execution (simulated - runs Java ProcessBuilder)
    // ────────────────────────────────────────────────────────────────────────

    private String executeScript(String payload) throws Exception {
        JsonNode node = objectMapper.readTree(payload);
        String command = node.get("command").asText();

        // Security: only allow echo and harmless commands in this demo
        // In production, you'd use a sandboxed execution environment
        if (!command.startsWith("echo")) {
            // Simulate script execution safely
            log.warn("Script execution simulated for safety: {}", command);
            return simulateScript(command);
        }

        ProcessBuilder pb = new ProcessBuilder("bash", "-c", command);
        pb.redirectErrorStream(true);

        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes());
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new RuntimeException("Script exited with code " + exitCode + ": " + output);
        }

        return output.trim();
    }

    private String simulateScript(String command) {
        // Realistic simulation for demo environments
        return String.format(
            "SIMULATED OUTPUT\nCommand: %s\nTimestamp: %s\nStatus: SUCCESS\nExit Code: 0",
            command,
            java.time.LocalDateTime.now()
        );
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "... [truncated]" : s;
    }
}
