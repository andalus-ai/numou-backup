package tech.kayys.numou.backup.domain;

public enum BackupStrategy {
    FULL,
    INCREMENTAL,
    DIFFERENTIAL,
    SNAPSHOT,
    CONTINUOUS_LOG
}
