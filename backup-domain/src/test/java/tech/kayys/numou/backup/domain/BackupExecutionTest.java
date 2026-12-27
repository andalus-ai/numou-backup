package tech.kayys.numou.backup.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class BackupExecutionTest {
    private final Instant requestedAt = Instant.parse("2026-12-28T00:00:00Z");

    @Test
    void followsTheHappyPath() {
        var execution = new BackupExecution(ExecutionId.generate(), BackupId.generate(),
                "tenant-a", "postgres-primary", requestedAt);

        execution.beginValidation();
        execution.beginCapture();
        execution.beginTransfer();
        execution.beginVerification();
        execution.complete(requestedAt.plusSeconds(30));

        assertEquals(ExecutionStatus.COMPLETED, execution.status());
        assertEquals(requestedAt.plusSeconds(30), execution.completedAt().orElseThrow());
        assertTrue(execution.failureCode().isEmpty());
    }

    @Test
    void rejectsSkippedLifecycleStages() {
        var execution = new BackupExecution(ExecutionId.generate(), BackupId.generate(),
                "tenant-a", "postgres-primary", requestedAt);

        assertThrows(IllegalStateException.class, execution::beginCapture);
        assertEquals(ExecutionStatus.REQUESTED, execution.status());
    }

    @Test
    void terminalExecutionCannotBeChanged() {
        var execution = new BackupExecution(ExecutionId.generate(), BackupId.generate(),
                "tenant-a", "postgres-primary", requestedAt);
        execution.fail("SOURCE_UNAVAILABLE", requestedAt.plusSeconds(2));

        assertThrows(IllegalStateException.class, execution::beginValidation);
        assertThrows(IllegalStateException.class,
                () -> execution.cancel(requestedAt.plusSeconds(3)));
        assertEquals(ExecutionStatus.FAILED, execution.status());
    }

    @Test
    void rejectsCompletionBeforeRequest() {
        var execution = new BackupExecution(ExecutionId.generate(), BackupId.generate(),
                "tenant-a", "postgres-primary", requestedAt);
        execution.beginValidation();
        execution.beginCapture();
        execution.beginTransfer();
        execution.beginVerification();

        assertThrows(IllegalArgumentException.class,
                () -> execution.complete(requestedAt.minusSeconds(1)));
        assertEquals(ExecutionStatus.VERIFYING, execution.status());
        assertTrue(execution.completedAt().isEmpty());
    }

    @Test
    void requiresExplicitTenantAndSource() {
        assertThrows(IllegalArgumentException.class,
                () -> new BackupExecution(ExecutionId.generate(), BackupId.generate(),
                        " ", "source", requestedAt));
    }
}
