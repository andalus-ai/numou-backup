package tech.kayys.numou.backup.application;

import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.backup.application.BackupSubmissionTransaction.OutboxEvent;
import tech.kayys.numou.backup.application.BackupSubmissionTransaction.Submission;
import tech.kayys.numou.backup.domain.BackupExecution;
import tech.kayys.numou.backup.domain.BackupId;
import tech.kayys.numou.backup.domain.ExecutionId;
import tech.kayys.numou.backup.domain.IdempotencyScope;

/** Coordinates the acceptance of a backup command through one atomic persistence port. */
public final class BackupSubmissionService {
    public static final String OPERATION_TYPE = "BACKUP_SUBMISSION";
    public static final String EVENT_TYPE = "backup.execution.requested";

    private final BackupSubmissionTransaction transaction;

    public BackupSubmissionService(BackupSubmissionTransaction transaction) {
        this.transaction = Objects.requireNonNull(transaction, "transaction must not be null");
    }

    public BackupSubmissionTransaction.SubmissionResult submit(SubmitBackupCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        var executionId = ExecutionId.generate();
        var execution = new BackupExecution(
                executionId,
                BackupId.generate(),
                command.tenantId(),
                command.sourceId(),
                command.requestedAt());
        var event = new OutboxEvent(
                UUID.randomUUID(),
                EVENT_TYPE,
                executionId.value().toString(),
                1,
                command.requestedAt());
        var submission = new Submission(
                new IdempotencyScope(command.tenantId(), OPERATION_TYPE),
                command.idempotencyKey(),
                command.requestFingerprint(),
                UUID.randomUUID(),
                command.idempotencyLease(),
                command.requestedAt(),
                command.idempotencyExpiresAt(),
                execution,
                event);
        return transaction.submit(submission);
    }
}
