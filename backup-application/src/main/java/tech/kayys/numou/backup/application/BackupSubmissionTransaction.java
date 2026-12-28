package tech.kayys.numou.backup.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.backup.domain.BackupExecution;
import tech.kayys.numou.backup.domain.IdempotencyKey;
import tech.kayys.numou.backup.domain.IdempotencyScope;
import tech.kayys.numou.backup.domain.RequestFingerprint;

/**
 * Atomic persistence boundary for accepting a backup command.
 *
 * <p>An implementation must commit the idempotency reservation, initial execution
 * record, and outbox event in one local database transaction. It must not delegate
 * these writes to independent stores and describe the result as atomic.</p>
 */
public interface BackupSubmissionTransaction {
    SubmissionResult submit(Submission submission);

    record Submission(
            IdempotencyScope scope,
            IdempotencyKey key,
            RequestFingerprint fingerprint,
            UUID claimantId,
            Duration leaseDuration,
            Instant requestedAt,
            Instant idempotencyExpiresAt,
            BackupExecution execution,
            OutboxEvent outboxEvent) {
        public Submission {
            Objects.requireNonNull(scope, "scope must not be null");
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(fingerprint, "fingerprint must not be null");
            Objects.requireNonNull(claimantId, "claimantId must not be null");
            Objects.requireNonNull(leaseDuration, "leaseDuration must not be null");
            Objects.requireNonNull(requestedAt, "requestedAt must not be null");
            Objects.requireNonNull(idempotencyExpiresAt, "idempotencyExpiresAt must not be null");
            Objects.requireNonNull(execution, "execution must not be null");
            Objects.requireNonNull(outboxEvent, "outboxEvent must not be null");
            if (leaseDuration.isZero() || leaseDuration.isNegative()) {
                throw new IllegalArgumentException("leaseDuration must be positive");
            }
            if (!idempotencyExpiresAt.isAfter(requestedAt.plus(leaseDuration))) {
                throw new IllegalArgumentException("idempotency expiry must outlive the initial lease");
            }
            if (!scope.tenantId().equals(execution.tenantId())) {
                throw new IllegalArgumentException("idempotency scope and execution tenant must match");
            }
            if (!outboxEvent.aggregateId().equals(execution.id().value().toString())) {
                throw new IllegalArgumentException("outbox aggregate must identify the submitted execution");
            }
        }
    }

    enum SubmissionStatus {
        ACCEPTED,
        REPLAY,
        IN_PROGRESS,
        FINGERPRINT_CONFLICT
    }

    record SubmissionResult(SubmissionStatus status, String executionId) {
        public SubmissionResult {
            Objects.requireNonNull(status, "status must not be null");
            if (status == SubmissionStatus.ACCEPTED || status == SubmissionStatus.REPLAY) {
                if (executionId == null || executionId.isBlank()) {
                    throw new IllegalArgumentException("accepted and replay results require executionId");
                }
            }
        }
    }

    record OutboxEvent(
            UUID eventId,
            String eventType,
            String aggregateId,
            int schemaVersion,
            Instant occurredAt) {
        public OutboxEvent {
            Objects.requireNonNull(eventId, "eventId must not be null");
            eventType = requireText(eventType, "eventType");
            aggregateId = requireText(aggregateId, "aggregateId");
            if (schemaVersion <= 0) throw new IllegalArgumentException("schemaVersion must be positive");
            Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        }

        private static String requireText(String value, String name) {
            if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
            return value.trim();
        }
    }
}
