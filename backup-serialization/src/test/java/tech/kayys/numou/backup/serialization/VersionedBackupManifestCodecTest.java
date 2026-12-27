package tech.kayys.numou.backup.serialization;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.backup.domain.*;

class VersionedBackupManifestCodecTest {
    private final VersionedBackupManifestCodec codec = new VersionedBackupManifestCodec();

    private BackupManifest manifest() {
        return new BackupManifest(1, BackupId.generate(), "tenant-a", "source-a",
                BackupStrategy.INCREMENTAL, ConsistencyLevel.APPLICATION_CONSISTENT,
                Instant.parse("2026-12-28T01:02:03Z"),
                List.of(new ArtifactManifest("artifact-1", "application/octet-stream", 42,
                        "SHA-256", "a".repeat(64), "vault://backup/artifact-1")),
                Optional.of(BackupId.generate()));
    }

    @Test
    void roundTripsVersionedManifestWithoutChangingDomainValue() {
        var original = manifest();
        assertEquals(original, codec.decode(codec.encode(original)));
    }

    @Test
    void rejectsUnsupportedSchemaVersionOnEncode() {
        var original = manifest();
        var unsupported = new BackupManifest(2, original.backupId(), original.tenantId(),
                original.sourceId(), original.strategy(), original.consistencyLevel(),
                original.capturedAt(), original.artifacts(), original.parentBackupId());
        assertThrows(UnsupportedManifestSchemaException.class, () -> codec.encode(unsupported));
    }

    @Test
    void rejectsUnsupportedSchemaVersionOnDecode() {
        var json = """
                {
                  "schemaVersion": 2,
                  "backupId": {"value": "00000000-0000-0000-0000-000000000001"},
                  "tenantId": "tenant-a",
                  "sourceId": "source-a",
                  "strategy": "FULL",
                  "consistencyLevel": "CRASH_CONSISTENT",
                  "capturedAt": "2026-12-28T00:00:00Z",
                  "artifacts": [{
                    "artifactId": "artifact-1",
                    "mediaType": "application/octet-stream",
                    "sizeBytes": 1,
                    "checksumAlgorithm": "SHA-256",
                    "checksum": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                    "destinationReference": "vault://backup/artifact-1"
                  }],
                  "parentBackupId": null
                }
                """;
        assertThrows(UnsupportedManifestSchemaException.class,
                () -> codec.decode(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsMalformedJson() {
        assertThrows(IllegalArgumentException.class,
                () -> codec.decode("{not-json}".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}
