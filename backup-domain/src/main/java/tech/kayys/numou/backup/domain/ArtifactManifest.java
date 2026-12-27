package tech.kayys.numou.backup.domain;

import java.util.Objects;

public record ArtifactManifest(
        String artifactId,
        String mediaType,
        long sizeBytes,
        String checksumAlgorithm,
        String checksum,
        String destinationReference) {

    public ArtifactManifest {
        artifactId = requireText(artifactId, "artifactId");
        mediaType = requireText(mediaType, "mediaType");
        if (sizeBytes < 0) throw new IllegalArgumentException("sizeBytes must be >= 0");
        checksumAlgorithm = requireText(checksumAlgorithm, "checksumAlgorithm");
        checksum = requireText(checksum, "checksum");
        destinationReference = requireText(destinationReference, "destinationReference");
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
