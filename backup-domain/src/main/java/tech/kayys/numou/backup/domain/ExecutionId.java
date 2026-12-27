package tech.kayys.numou.backup.domain;

import java.util.Objects;
import java.util.UUID;

public record ExecutionId(UUID value) {
    public ExecutionId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static ExecutionId generate() {
        return new ExecutionId(UUID.randomUUID());
    }
}
