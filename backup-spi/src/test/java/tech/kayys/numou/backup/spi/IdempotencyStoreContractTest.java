package tech.kayys.numou.backup.spi;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.backup.domain.IdempotencyKey;
import tech.kayys.numou.backup.domain.IdempotencyScope;
import tech.kayys.numou.backup.domain.RequestFingerprint;

class IdempotencyStoreContractTest {
    @Test
    void claimedResultRequiresFencingTokenAndLease() {
        assertThrows(IllegalArgumentException.class,
                () -> new IdempotencyStore.ClaimResult(IdempotencyStore.ClaimStatus.CLAIMED, null, null, null));
    }

    @Test
    void replayRequiresCompletedOperationReference() {
        assertThrows(IllegalArgumentException.class,
                () -> new IdempotencyStore.ClaimResult(IdempotencyStore.ClaimStatus.REPLAY, null, null, null));
    }

    @Test
    void rejectsExpiredClaimRequest() {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new IdempotencyStore.ClaimRequest(
                new IdempotencyScope("tenant", "backup.create"),
                new IdempotencyKey("request-1"),
                new RequestFingerprint("sha256:" + "a".repeat(64)),
                UUID.randomUUID(),
                java.time.Duration.ofSeconds(30),
                now,
                now));
    }

    @Test
    void completionRequiresStableScopeKeyFingerprintAndFence() {
        var scope = new IdempotencyScope("tenant-a", "backup.create");
        var key = new IdempotencyKey("key-1");
        var fingerprint = new RequestFingerprint("sha256:" + "b".repeat(64));
        var completion = new IdempotencyStore.Completion(scope, key, fingerprint,
                1L, "execution-1", Instant.parse("2026-01-01T00:00:00Z"));
        assertEquals("execution-1", completion.operationId());
    }
}
