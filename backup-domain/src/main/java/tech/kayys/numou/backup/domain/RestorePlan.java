package tech.kayys.numou.backup.domain;

import java.time.Instant;
import java.util.Objects;

public record RestorePlan(
        String restoreId,
        BackupId backupId,
        String tenantId,
        String targetEnvironmentId,
        String targetResourceId,
        RestoreMode mode,
        RestoreConflictPolicy conflictPolicy,
        boolean approved,
        Instant plannedAt) {

    public RestorePlan {
        restoreId = requireText(restoreId, "restoreId");
        Objects.requireNonNull(backupId, "backupId must not be null");
        tenantId = requireText(tenantId, "tenantId");
        targetEnvironmentId = requireText(targetEnvironmentId, "targetEnvironmentId");
        targetResourceId = requireText(targetResourceId, "targetResourceId");
        Objects.requireNonNull(mode, "mode must not be null");
        Objects.requireNonNull(conflictPolicy, "conflictPolicy must not be null");
        Objects.requireNonNull(plannedAt, "plannedAt must not be null");

        if (mode == RestoreMode.IN_PLACE && !approved) {
            throw new IllegalArgumentException("in-place restore requires explicit approval");
        }
        if (mode == RestoreMode.STAGING && conflictPolicy == RestoreConflictPolicy.REPLACE) {
            throw new IllegalArgumentException("staging restore cannot replace an existing target");
        }
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
