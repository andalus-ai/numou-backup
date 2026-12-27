package tech.kayys.numou.backup.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public final class BackupExecution {
    private final ExecutionId id;
    private final BackupId backupId;
    private final String tenantId;
    private final String sourceId;
    private final Instant requestedAt;
    private ExecutionStatus status;
    private Instant completedAt;
    private String failureCode;

    public BackupExecution(ExecutionId id, BackupId backupId, String tenantId,
                           String sourceId, Instant requestedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.backupId = Objects.requireNonNull(backupId, "backupId must not be null");
        this.tenantId = requireText(tenantId, "tenantId");
        this.sourceId = requireText(sourceId, "sourceId");
        this.requestedAt = Objects.requireNonNull(requestedAt, "requestedAt must not be null");
        this.status = ExecutionStatus.REQUESTED;
    }

    public void beginValidation() { transition(ExecutionStatus.REQUESTED, ExecutionStatus.VALIDATING); }
    public void beginCapture() { transition(ExecutionStatus.VALIDATING, ExecutionStatus.CAPTURING); }
    public void beginTransfer() { transition(ExecutionStatus.CAPTURING, ExecutionStatus.TRANSFERRING); }
    public void beginVerification() { transition(ExecutionStatus.TRANSFERRING, ExecutionStatus.VERIFYING); }

    public void complete(Instant at) {
        Instant completionTime = requireNotBeforeRequest(at);
        transition(ExecutionStatus.VERIFYING, ExecutionStatus.COMPLETED);
        completedAt = completionTime;
    }

    public void markPartial(String code, Instant at) {
        markExceptional(ExecutionStatus.PARTIAL, code, at);
    }

    public void fail(String code, Instant at) {
        markExceptional(ExecutionStatus.FAILED, code, at);
    }

    public void cancel(Instant at) {
        markExceptional(ExecutionStatus.CANCELLED, "CANCELLED", at);
    }

    public void expire(Instant at) {
        markExceptional(ExecutionStatus.EXPIRED, "EXPIRED", at);
    }

    private void markExceptional(ExecutionStatus target, String code, Instant at) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Execution is already terminal: " + status);
        }
        String normalizedCode = requireText(code, "code");
        Instant completionTime = requireNotBeforeRequest(at);
        this.failureCode = normalizedCode;
        this.completedAt = completionTime;
        this.status = target;
    }

    private void transition(ExecutionStatus expected, ExecutionStatus target) {
        if (status != expected) {
            throw new IllegalStateException("Cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    private Instant requireNotBeforeRequest(Instant at) {
        Objects.requireNonNull(at, "at must not be null");
        if (at.isBefore(requestedAt)) {
            throw new IllegalArgumentException("completion time cannot precede request time");
        }
        return at;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    public ExecutionId id() { return id; }
    public BackupId backupId() { return backupId; }
    public String tenantId() { return tenantId; }
    public String sourceId() { return sourceId; }
    public Instant requestedAt() { return requestedAt; }
    public ExecutionStatus status() { return status; }
    public Optional<Instant> completedAt() { return Optional.ofNullable(completedAt); }
    public Optional<String> failureCode() { return Optional.ofNullable(failureCode); }
}
