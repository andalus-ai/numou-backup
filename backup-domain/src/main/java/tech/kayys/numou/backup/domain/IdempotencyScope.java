package tech.kayys.numou.backup.domain;

import java.util.Objects;

/** Tenant and operation namespace. Authentication and authorization are enforced separately. */
public record IdempotencyScope(String tenantId, String operationType) {
    public IdempotencyScope {
        tenantId = requireText(tenantId, "tenantId");
        operationType = requireText(operationType, "operationType");
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        value = value.trim();
        if (value.isEmpty() || value.length() > 128) {
            throw new IllegalArgumentException(name + " must contain 1..128 characters");
        }
        return value;
    }
}
