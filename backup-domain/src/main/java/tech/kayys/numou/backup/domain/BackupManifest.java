package tech.kayys.numou.backup.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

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
        Set<String> artifactIds = new HashSet<>();
        for (ArtifactManifest artifact : artifacts) {
            if (!artifactIds.add(artifact.artifactId())) {
                throw new IllegalArgumentException("manifest contains duplicate artifactId: " + artifact.artifactId());
            }
        }
        parentBackupId = Objects.requireNonNull(parentBackupId, "parentBackupId must not be null");
        if (parentBackupId.filter(backupId::equals).isPresent()) {
            throw new IllegalArgumentException("backup cannot be its own parent");
        }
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
