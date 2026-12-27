package tech.kayys.numou.backup.spi;

import java.util.Set;
import tech.kayys.numou.backup.domain.BackupStrategy;
import tech.kayys.numou.backup.domain.ConsistencyLevel;

public interface BackupSourceProvider {
    String providerId();

    SourceCapabilities capabilities();

    CaptureResult capture(CaptureRequest request) throws BackupProviderException;

    record SourceCapabilities(
            Set<BackupStrategy> strategies,
            Set<ConsistencyLevel> consistencyLevels,
            boolean supportsStreaming,
            boolean supportsCancellation) {
        public SourceCapabilities {
            strategies = Set.copyOf(strategies);
            consistencyLevels = Set.copyOf(consistencyLevels);
            if (strategies.isEmpty()) throw new IllegalArgumentException("strategies must not be empty");
            if (consistencyLevels.isEmpty()) throw new IllegalArgumentException("consistencyLevels must not be empty");
        }
    }

    record CaptureRequest(
            String operationId,
            String tenantId,
            String sourceId,
            BackupStrategy strategy,
            ConsistencyLevel requiredConsistency,
            String idempotencyKey) {
        public CaptureRequest {
            operationId = requireText(operationId, "operationId");
            tenantId = requireText(tenantId, "tenantId");
            sourceId = requireText(sourceId, "sourceId");
            if (strategy == null) throw new IllegalArgumentException("strategy must not be null");
            if (requiredConsistency == null) throw new IllegalArgumentException("requiredConsistency must not be null");
            idempotencyKey = requireText(idempotencyKey, "idempotencyKey");
        }
    }

    record CaptureResult(
            String captureReference,
            ConsistencyLevel achievedConsistency,
            java.time.Instant capturedAt) {
        public CaptureResult {
            captureReference = requireText(captureReference, "captureReference");
            if (achievedConsistency == null) throw new IllegalArgumentException("achievedConsistency must not be null");
            if (capturedAt == null) throw new IllegalArgumentException("capturedAt must not be null");
        }
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
