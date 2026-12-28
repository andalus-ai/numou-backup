package tech.kayys.numou.backup.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import tech.kayys.numou.backup.domain.BackupStrategy;
import tech.kayys.numou.backup.domain.ConsistencyLevel;
import tech.kayys.numou.backup.domain.IdempotencyKey;
import tech.kayys.numou.backup.domain.RequestFingerprint;

/** Authenticated application command; tenant authorization is performed before this use case. */
public record SubmitBackupCommand(
        String tenantId,
        String sourceId,
        BackupStrategy strategy,
        ConsistencyLevel requiredConsistency,
        IdempotencyKey idempotencyKey,
        RequestFingerprint requestFingerprint,
        Duration idempotencyLease,
        Instant idempotencyExpiresAt,
        Instant requestedAt) {
    public SubmitBackupCommand {
        tenantId = requireText(tenantId, "tenantId");
        sourceId = requireText(sourceId, "sourceId");
        Objects.requireNonNull(strategy, "strategy must not be null");
        Objects.requireNonNull(requiredConsistency, "requiredConsistency must not be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        Objects.requireNonNull(requestFingerprint, "requestFingerprint must not be null");
        Objects.requireNonNull(idempotencyLease, "idempotencyLease must not be null");
        Objects.requireNonNull(idempotencyExpiresAt, "idempotencyExpiresAt must not be null");
        Objects.requireNonNull(requestedAt, "requestedAt must not be null");
        if (idempotencyLease.isZero() || idempotencyLease.isNegative()) {
            throw new IllegalArgumentException("idempotencyLease must be positive");
        }
        if (!idempotencyExpiresAt.isAfter(requestedAt.plus(idempotencyLease))) {
            throw new IllegalArgumentException("idempotency expiry must outlive the initial lease");
        }
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
