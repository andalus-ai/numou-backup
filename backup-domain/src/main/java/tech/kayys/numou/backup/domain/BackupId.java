package tech.kayys.numou.backup.domain;

import java.util.Objects;
import java.util.UUID;

public record BackupId(UUID value) {
    public BackupId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static BackupId generate() {
        return new BackupId(UUID.randomUUID());
    }
}
