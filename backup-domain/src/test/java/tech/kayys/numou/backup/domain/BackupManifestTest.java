package tech.kayys.numou.backup.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BackupManifestTest {
    private ArtifactManifest artifact() {
        return new ArtifactManifest("artifact-1", "application/octet-stream", 128,
                "SHA-256", "a".repeat(64), "vault://backup/artifact-1");
    }

    @Test
    void snapshotsArtifactCollectionAndAcceptsFullBackup() {
        var mutable = new java.util.ArrayList<>(List.of(artifact()));
        var manifest = new BackupManifest(1, BackupId.generate(), "tenant-a", "source-a",
                BackupStrategy.FULL, ConsistencyLevel.APPLICATION_CONSISTENT,
                Instant.parse("2026-12-28T00:00:00Z"), mutable, Optional.empty());
        mutable.clear();

        assertEquals(1, manifest.artifacts().size());
    }

    @Test
    void incrementalBackupRequiresParent() {
        assertThrows(IllegalArgumentException.class, () -> new BackupManifest(
                1, BackupId.generate(), "tenant-a", "source-a", BackupStrategy.INCREMENTAL,
                ConsistencyLevel.CRASH_CONSISTENT, Instant.now(), List.of(artifact()), Optional.empty()));
    }

    @Test
    void fullBackupCannotHaveParent() {
        assertThrows(IllegalArgumentException.class, () -> new BackupManifest(
                1, BackupId.generate(), "tenant-a", "source-a", BackupStrategy.FULL,
                ConsistencyLevel.CRASH_CONSISTENT, Instant.now(), List.of(artifact()),
                Optional.of(BackupId.generate())));
    }

    @Test
    void manifestMustContainArtifact() {
        assertThrows(IllegalArgumentException.class, () -> new BackupManifest(
                1, BackupId.generate(), "tenant-a", "source-a", BackupStrategy.FULL,
                ConsistencyLevel.CRASH_CONSISTENT, Instant.now(), List.of(), Optional.empty()));
    }

    @Test
    void artifactIdsMustBeUniqueWithinManifest() {
        var duplicate = new ArtifactManifest("artifact-1", "application/json", 64,
                "SHA-256", "b".repeat(64), "vault://backup/other");
        assertThrows(IllegalArgumentException.class, () -> new BackupManifest(
                1, BackupId.generate(), "tenant-a", "source-a", BackupStrategy.FULL,
                ConsistencyLevel.CRASH_CONSISTENT, Instant.now(), List.of(artifact(), duplicate),
                Optional.empty()));
    }

    @Test
    void backupCannotBeItsOwnParent() {
        var backupId = BackupId.generate();
        assertThrows(IllegalArgumentException.class, () -> new BackupManifest(
                1, backupId, "tenant-a", "source-a", BackupStrategy.INCREMENTAL,
                ConsistencyLevel.CRASH_CONSISTENT, Instant.now(), List.of(artifact()),
                Optional.of(backupId)));
    }
}
