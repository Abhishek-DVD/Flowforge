
package com.flowforge.worker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.flowforge.worker.service.ProcessedTaskService;

// We've verified that an old worker cannot overwrite a task after a new worker acquires its lease.
//lease fencing is working as expected.

@SpringBootTest
class ProcessedTaskLeaseTest {

    @Autowired
    private ProcessedTaskService processedTaskService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void oldLeaseCannotCompleteReclaimedTask() {

        UUID taskId = UUID.randomUUID();
        UUID executionId = UUID.randomUUID();

        UUID oldLeaseToken = UUID.randomUUID();
        UUID newLeaseToken = UUID.randomUUID();

        try {
            // Insert a task currently owned by the new worker.
            jdbcTemplate.update("""
                    INSERT INTO processed_tasks (
                        id, task_id, execution_id, attempt_number,
                        lease_token, status, created_at, updated_at
                    )
                    VALUES (?, ?, ?, 1, ?, 'PROCESSING', ?, ?)
                    """,
                    UUID.randomUUID(),
                    taskId,
                    executionId,
                    newLeaseToken,
                    Timestamp.from(Instant.now()),
                    Timestamp.from(Instant.now()));

            // Old worker attempts to complete using its expired token.
            boolean completed = processedTaskService.completeTaskWithLease(
                    taskId,
                    1,
                    oldLeaseToken,
                    Map.of("message", "Old worker result"));

            assertFalse(completed);

            // Verify that the new worker still owns the task.
            String status = jdbcTemplate.queryForObject(
                    "SELECT status FROM processed_tasks WHERE task_id = ?",
                    String.class,
                    taskId);

            UUID storedToken = jdbcTemplate.queryForObject(
                    "SELECT lease_token FROM processed_tasks WHERE task_id = ?",
                    UUID.class,
                    taskId);

            assertEquals("PROCESSING", status);
            assertEquals(newLeaseToken, storedToken);

            boolean completedByCurrentWorker = processedTaskService.completeTaskWithLease(
                    taskId,
                    1,
                    newLeaseToken,
                    Map.of("message", "Current worker result"));

            assertEquals(true, completedByCurrentWorker);

            String finalStatus = jdbcTemplate.queryForObject(
                    "SELECT status FROM processed_tasks WHERE task_id = ?",
                    String.class,
                    taskId);

            assertEquals("COMPLETED", finalStatus);

        } finally {
            jdbcTemplate.update(
                    "DELETE FROM processed_tasks WHERE task_id = ?",
                    taskId);
        }
    }
}
