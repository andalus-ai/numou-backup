package tech.kayys.numou.backup.spi;

import java.io.InputStream;

public interface BackupDestinationProvider {
    String providerId();

    DestinationCapabilities capabilities();

    WriteSession beginWrite(WriteRequest request) throws BackupProviderException;

    interface WriteSession extends AutoCloseable {
        void write(InputStream content) throws BackupProviderException;
        StoredArtifact finalizeWrite() throws BackupProviderException;
        void abort() throws BackupProviderException;
        @Override
        void close() throws BackupProviderException;
    }

    record DestinationCapabilities(
            boolean supportsStreaming,
            boolean supportsResumableUpload,
            boolean supportsImmutableRetention,
            boolean supportsRangeRead) { }

    record WriteRequest(
            String operationId,
            String artifactId,
            String tenantId,
            String mediaType,
            long expectedSizeBytes,
            String checksumAlgorithm,
            String expectedChecksum,
            java.time.Instant retainUntil) {
        public WriteRequest {
            operationId = requireText(operationId, "operationId");
            artifactId = requireText(artifactId, "artifactId");
            tenantId = requireText(tenantId, "tenantId");
            mediaType = requireText(mediaType, "mediaType");
            if (expectedSizeBytes < 0) throw new IllegalArgumentException("expectedSizeBytes must be >= 0");
            checksumAlgorithm = requireText(checksumAlgorithm, "checksumAlgorithm");
            expectedChecksum = requireText(expectedChecksum, "expectedChecksum");
        }
    }

    record StoredArtifact(
            String artifactId,
            String destinationReference,
            long sizeBytes,
            String checksumAlgorithm,
            String checksum) {
        public StoredArtifact {
            artifactId = requireText(artifactId, "artifactId");
            destinationReference = requireText(destinationReference, "destinationReference");
            if (sizeBytes < 0) throw new IllegalArgumentException("sizeBytes must be >= 0");
            checksumAlgorithm = requireText(checksumAlgorithm, "checksumAlgorithm");
            checksum = requireText(checksum, "checksum");
        }
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
