package tech.kayys.numou.backup.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RestorePlanTest {
    @Test
    void stagingIsTheSupportedSafeDefault() {
        var plan = new RestorePlan("restore-1", BackupId.generate(), "tenant-a",
                "staging-eu", "database-copy", RestoreMode.STAGING,
                RestoreConflictPolicy.FAIL, false, Instant.parse("2026-12-28T00:00:00Z"));

        assertEquals(RestoreMode.STAGING, plan.mode());
    }

    @Test
    void inPlaceRestoreCanBePlannedBeforeApprovalButCannotExecute() {
        var plan = new RestorePlan("restore-2", BackupId.generate(), "tenant-a",
                "production", "primary-database", RestoreMode.IN_PLACE,
                RestoreConflictPolicy.REPLACE, false, Instant.now());

        assertFalse(plan.isExecutionAuthorized());
    }

    @Test
    void approvedInPlaceRestoreCanPassApprovalGate() {
        var plan = new RestorePlan("restore-4", BackupId.generate(), "tenant-a",
                "production", "primary-database", RestoreMode.IN_PLACE,
                RestoreConflictPolicy.REPLACE, true, Instant.now());

        assertTrue(plan.isExecutionAuthorized());
    }

    @Test
    void stagingCannotUseReplaceConflictPolicy() {
        assertThrows(IllegalArgumentException.class, () -> new RestorePlan(
                "restore-3", BackupId.generate(), "tenant-a", "staging",
                "database-copy", RestoreMode.STAGING, RestoreConflictPolicy.REPLACE,
                false, Instant.now()));
    }
}
