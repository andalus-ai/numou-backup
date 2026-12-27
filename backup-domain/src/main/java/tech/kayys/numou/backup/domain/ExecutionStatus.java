package tech.kayys.numou.backup.domain;

public enum ExecutionStatus {
    REQUESTED,
    VALIDATING,
    CAPTURING,
    TRANSFERRING,
    VERIFYING,
    COMPLETED,
    PARTIAL,
    FAILED,
    CANCELLED,
    EXPIRED;

    public boolean isTerminal() {
        return switch (this) {
            case COMPLETED, PARTIAL, FAILED, CANCELLED, EXPIRED -> true;
            default -> false;
        };
    }
}
