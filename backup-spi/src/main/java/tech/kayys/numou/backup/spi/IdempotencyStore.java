package tech.kayys.numou.backup.spi;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.backup.domain.IdempotencyKey;
import tech.kayys.numou.backup.domain.IdempotencyScope;
import tech.kayys.numou.backup.domain.RequestFingerprint;

/**
 * Durable, atomic idempotency reservation contract.
 *
 * <p>Implementations must persist claims across process restarts and provide
 * linearizable compare-and-set semantics for a (scope, key) pair. A tenant
 * scope is a namespace, not proof of caller authorization.</p>
 */
public interface IdempotencyStore {
    ClaimResult claim(ClaimRequest request) throws IdempotencyStoreException;

    void renew(LeaseRenewal renewal) throws IdempotencyStoreException;

    void complete(Completion completion) throws IdempotencyStoreException;

    record ClaimRequest(
            IdempotencyScope scope,
            IdempotencyKey key,
            RequestFingerprint fingerprint,
            UUID claimantId,
            Duration leaseDuration,
            Instant now,
            Instant expiresAt) {
        public ClaimRequest {
            Objects.requireNonNull(scope, "scope must not be null");
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(fingerprint, "fingerprint must not be null");
            Objects.requireNonNull(claimantId, "claimantId must not be null");
            Objects.requireNonNull(leaseDuration, "leaseDuration must not be null");
            Objects.requireNonNull(now, "now must not be null");
            Objects.requireNonNull(expiresAt, "expiresAt must not be null");
            if (leaseDuration.isZero() || leaseDuration.isNegative()) throw new IllegalArgumentException("leaseDuration must be positive");
            if (!expiresAt.isAfter(now.plus(leaseDuration))) throw new IllegalArgumentException("expiresAt must be after the requested lease");
        }
    }

    enum ClaimStatus { CLAIMED, IN_PROGRESS, REPLAY, FINGERPRINT_CONFLICT }

    record ClaimResult(
            ClaimStatus status,
            long fencingToken,
            Instant leaseExpiresAt,
            String completedOperationId) {
        public ClaimResult {
            Objects.requireNonNull(status, "status must not be null");
            if (status == ClaimStatus.CLAIMED && (fencingToken <= 0 || leaseExpiresAt == null)) {
                throw new IllegalArgumentException("a claimed result requires a fencing token and lease expiry");
            }
            if (status == ClaimStatus.REPLAY && (completedOperationId == null || completedOperationId.isBlank())) {
                throw new IllegalArgumentException("a replay result requires completedOperationId");
            }
        }
    }

    record LeaseRenewal(
            IdempotencyScope scope,
            IdempotencyKey key,
            RequestFingerprint fingerprint,
            long fencingToken,
            Instant renewedAt,
            Instant newLeaseExpiresAt) {
        public LeaseRenewal {
            Objects.requireNonNull(scope, "scope must not be null");
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(fingerprint, "fingerprint must not be null");
            if (fencingToken <= 0) throw new IllegalArgumentException("fencingToken must be positive");
            Objects.requireNonNull(renewedAt, "renewedAt must not be null");
            Objects.requireNonNull(newLeaseExpiresAt, "newLeaseExpiresAt must not be null");
            if (!newLeaseExpiresAt.isAfter(renewedAt)) throw new IllegalArgumentException("new lease expiry must be after renewal time");
        }
    }

    record Completion(
            IdempotencyScope scope,
            IdempotencyKey key,
            RequestFingerprint fingerprint,
            long fencingToken,
            String operationId,
            Instant completedAt) {
        public Completion {
            Objects.requireNonNull(scope, "scope must not be null");
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(fingerprint, "fingerprint must not be null");
            if (fencingToken <= 0) throw new IllegalArgumentException("fencingToken must be positive");
            if (operationId == null || operationId.isBlank()) throw new IllegalArgumentException("operationId must not be blank");
            Objects.requireNonNull(completedAt, "completedAt must not be null");
        }
    }
}
