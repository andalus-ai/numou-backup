package tech.kayys.numou.backup.domain;

import java.time.Instant;
import java.util.Objects;

public record BackupPlan(
        BackupPlanId id,
        String tenantId,
        String sourceId,
        BackupStrategy strategy,
        ConsistencyLevel requiredConsistency,
        boolean enabled,
        Instant createdAt) {

    public BackupPlan {
        Objects.requireNonNull(id, "id must not be null");
        tenantId = requireText(tenantId, "tenantId");
        sourceId = requireText(sourceId, "sourceId");
        Objects.requireNonNull(strategy, "strategy must not be null");
        Objects.requireNonNull(requiredConsistency, "requiredConsistency must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
