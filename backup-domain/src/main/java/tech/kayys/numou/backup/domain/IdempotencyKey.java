package tech.kayys.numou.backup.domain;

import java.util.Objects;

/** Opaque caller-supplied key. Never use it as an authorization credential. */
public record IdempotencyKey(String value) {
    public IdempotencyKey {
        Objects.requireNonNull(value, "value must not be null");
        value = value.trim();
        if (value.isEmpty() || value.length() > 200) {
            throw new IllegalArgumentException("idempotency key must contain 1..200 characters");
        }
    }
}
