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

}
