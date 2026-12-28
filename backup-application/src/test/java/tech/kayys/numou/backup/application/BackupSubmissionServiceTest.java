package tech.kayys.numou.backup.application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.backup.application.BackupSubmissionTransaction.Submission;
import tech.kayys.numou.backup.application.BackupSubmissionTransaction.SubmissionResult;
import tech.kayys.numou.backup.application.BackupSubmissionTransaction.SubmissionStatus;
import tech.kayys.numou.backup.domain.BackupStrategy;
import tech.kayys.numou.backup.domain.ConsistencyLevel;
import tech.kayys.numou.backup.domain.IdempotencyKey;
import tech.kayys.numou.backup.domain.RequestFingerprint;

class BackupSubmissionServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-28T00:00:00Z");

    @Test
    void createsExecutionAndOutboxEnvelopeForSingleAtomicBoundary() {
        AtomicReference<Submission> captured = new AtomicReference<>();
        var service = new BackupSubmissionService(submission -> {
            captured.set(submission);
            return new SubmissionResult(SubmissionStatus.ACCEPTED,
                    submission.execution().id().value().toString());
        });

        var result = service.submit(command());

        assertEquals(SubmissionStatus.ACCEPTED, result.status());
        var submission = captured.get();
        assertNotNull(submission);
        assertEquals("tenant-a", submission.scope().tenantId());
        assertEquals(BackupSubmissionService.OPERATION_TYPE, submission.scope().operationType());
        assertEquals(submission.execution().id().value().toString(), submission.outboxEvent().aggregateId());
        assertEquals(BackupSubmissionService.EVENT_TYPE, submission.outboxEvent().eventType());
        assertEquals(submission.execution().requestedAt(), submission.outboxEvent().occurredAt());
    }

    @Test
    void returnsReplayWithoutRequiringServiceToInventExecutionLookupSemantics() {
        var service = new BackupSubmissionService(submission ->
                new SubmissionResult(SubmissionStatus.REPLAY, "existing-execution"));

        var result = service.submit(command());

        assertEquals(SubmissionStatus.REPLAY, result.status());
        assertEquals("existing-execution", result.executionId());
    }

    @Test
    void rejectsTenantMismatchAtTransactionBoundary() {
        var execution = new tech.kayys.numou.backup.domain.BackupExecution(
                tech.kayys.numou.backup.domain.ExecutionId.generate(),
                tech.kayys.numou.backup.domain.BackupId.generate(),
                "tenant-b", "source-a", NOW);
        var event = new BackupSubmissionTransaction.OutboxEvent(
                java.util.UUID.randomUUID(), "backup.execution.requested",
                execution.id().value().toString(), 1, NOW);

        assertThrows(IllegalArgumentException.class, () -> new Submission(
                new tech.kayys.numou.backup.domain.IdempotencyScope("tenant-a", "BACKUP_SUBMISSION"),
                new IdempotencyKey("key-1"),
                new RequestFingerprint("sha256:" + "a".repeat(64)),
                java.util.UUID.randomUUID(),
                Duration.ofMinutes(2),
                NOW,
                NOW.plus(Duration.ofDays(1)),
                execution,
                event));
    }

    private static SubmitBackupCommand command() {
        return new SubmitBackupCommand(
                "tenant-a", "source-a", BackupStrategy.FULL,
                ConsistencyLevel.APPLICATION_CONSISTENT,
                new IdempotencyKey("key-1"),
                new RequestFingerprint("sha256:" + "a".repeat(64)),
                Duration.ofMinutes(2),
                NOW.plus(Duration.ofDays(1)),
                NOW);
    }
}
