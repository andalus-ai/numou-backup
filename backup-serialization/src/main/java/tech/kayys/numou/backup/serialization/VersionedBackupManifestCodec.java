package tech.kayys.numou.backup.serialization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.util.Objects;
import tech.kayys.numou.backup.domain.BackupManifest;

/**
 * JSON codec for the portable backup manifest document.
 *
 * <p>The schema version is checked before a document is exposed to callers.
 * Runtime and storage adapters should depend on this module rather than
 * adding serialization annotations or dependencies to the domain model.</p>
 */
public final class VersionedBackupManifestCodec {
    public static final int SUPPORTED_SCHEMA_VERSION = 1;

    private final ObjectMapper mapper;

    public VersionedBackupManifestCodec() {
        this(new ObjectMapper()
                .registerModule(new Jdk8Module())
                .registerModule(new JavaTimeModule())
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
    }

    VersionedBackupManifestCodec(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public byte[] encode(BackupManifest manifest) {
        Objects.requireNonNull(manifest, "manifest must not be null");
        requireSupportedVersion(manifest.schemaVersion());
        try {
            return mapper.writeValueAsBytes(manifest);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Unable to encode backup manifest", exception);
        }
    }

    public BackupManifest decode(byte[] document) {
        Objects.requireNonNull(document, "document must not be null");
        try {
            BackupManifest manifest = mapper.readValue(document, BackupManifest.class);
            if (manifest == null) {
                throw new IllegalArgumentException("Backup manifest document must not be null");
            }
            requireSupportedVersion(manifest.schemaVersion());
            return manifest;
        } catch (IOException exception) {
            throw new IllegalArgumentException("Invalid backup manifest document", exception);
        }
    }

    private static void requireSupportedVersion(int schemaVersion) {
        if (schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            throw new UnsupportedManifestSchemaException(schemaVersion, SUPPORTED_SCHEMA_VERSION);
        }
    }
}
