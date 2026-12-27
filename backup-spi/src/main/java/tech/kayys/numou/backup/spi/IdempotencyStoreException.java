package tech.kayys.numou.backup.spi;

public class IdempotencyStoreException extends Exception {
    public IdempotencyStoreException(String message) { super(message); }
    public IdempotencyStoreException(String message, Throwable cause) { super(message, cause); }
}
