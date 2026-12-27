package tech.kayys.numou.backup.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record BackupManifest(
        int schemaVersion,
        BackupId backupId,
        String tenantId,
        String sourceId,
        BackupStrategy strategy,
        ConsistencyLevel consistencyLevel,
        Instant capturedAt,
        List<ArtifactManifest> artifacts,
        Optional<BackupId> parentBackupId) {

    public BackupManifest {
        if (schemaVersion < 1) throw new IllegalArgumentException("schemaVersion must be positive");
        Objects.requireNonNull(backupId, "backupId must not be null");
        tenantId = requireText(tenantId, "tenantId");
        sourceId = requireText(sourceId, "sourceId");
        Objects.requireNonNull(strategy, "strategy must not be null");
        Objects.requireNonNull(consistencyLevel, "consistencyLevel must not be null");
        Objects.requireNonNull(capturedAt, "capturedAt must not be null");
        artifacts = List.copyOf(Objects.requireNonNull(artifacts, "artifacts must not be null"));
        if (artifacts.isEmpty()) throw new IllegalArgumentException("manifest must contain at least one artifact");
        parentBackupId = Objects.requireNonNull(parentBackupId, "parentBackupId must not be null");
        if (strategy == BackupStrategy.FULL && parentBackupId.isPresent()) {
            throw new IllegalArgumentException("full backup cannot declare a parent backup");
        }
        if ((strategy == BackupStrategy.INCREMENTAL || strategy == BackupStrategy.DIFFERENTIAL)
                && parentBackupId.isEmpty()) {
            throw new IllegalArgumentException("incremental and differential backups require a parent backup");
        }
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
