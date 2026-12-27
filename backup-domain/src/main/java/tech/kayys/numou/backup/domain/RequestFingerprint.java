package tech.kayys.numou.backup.domain;

import java.util.Objects;

/** Stable digest of the canonical operation request; never store the raw request payload here. */
public record RequestFingerprint(String value) {
    public RequestFingerprint {
        Objects.requireNonNull(value, "value must not be null");
        value = value.trim();
        if (!value.matches("sha256:[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException("fingerprint must use sha256:<64 hex characters>");
        }
        value = value.toLowerCase(java.util.Locale.ROOT);
    }
}
