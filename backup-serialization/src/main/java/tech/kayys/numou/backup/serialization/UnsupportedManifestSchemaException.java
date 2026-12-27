package tech.kayys.numou.backup.serialization;

public final class UnsupportedManifestSchemaException extends IllegalArgumentException {
    public UnsupportedManifestSchemaException(int actualVersion, int supportedVersion) {
        super("Unsupported backup manifest schema version " + actualVersion
                + "; this codec supports version " + supportedVersion);
    }
}
