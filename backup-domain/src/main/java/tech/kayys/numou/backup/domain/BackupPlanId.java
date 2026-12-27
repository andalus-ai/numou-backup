package tech.kayys.numou.backup.domain;

import java.util.Objects;
import java.util.UUID;

public record BackupPlanId(UUID value) {
    public BackupPlanId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static BackupPlanId generate() {
        return new BackupPlanId(UUID.randomUUID());
    }
}
