package tech.kayys.numou.backup.spi;

public class BackupProviderException extends Exception {
    public BackupProviderException(String message) {
        super(message);
    }

    public BackupProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
