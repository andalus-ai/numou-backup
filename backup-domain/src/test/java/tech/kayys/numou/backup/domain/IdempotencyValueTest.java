package tech.kayys.numou.backup.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class IdempotencyValueTest {
    @Test
    void normalizesScopeAndFingerprint() {
        var scope = new IdempotencyScope(" tenant-a ", " BACKUP.CREATE ");
        var fingerprint = new RequestFingerprint("sha256:" + "A".repeat(64));
        assertEquals("tenant-a", scope.tenantId());
        assertEquals("BACKUP.CREATE", scope.operationType());
        assertEquals("sha256:" + "a".repeat(64), fingerprint.value());
    }

    @Test
    void rejectsBlankOrOversizedKeys() {
        assertThrows(IllegalArgumentException.class, () -> new IdempotencyKey(" "));
        assertThrows(IllegalArgumentException.class, () -> new IdempotencyKey("x".repeat(201)));
    }

    @Test
    void rejectsNonSha256Fingerprint() {
        assertThrows(IllegalArgumentException.class, () -> new RequestFingerprint("payload"));
    }

    @Test
    void rejectsExpiredClaimRequest() {
        var now = java.time.Instant.parse("2026-01-01T00:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new tech.kayys.numou.backup.spi.IdempotencyStore.ClaimRequest(
                new IdempotencyScope("tenant", "backup.create"),
                new IdempotencyKey("request-1"),
                new RequestFingerprint("sha256:" + "a".repeat(64)),
                java.util.UUID.randomUUID(),
                java.time.Duration.ofSeconds(30),
                now,
                now));
    }
}
