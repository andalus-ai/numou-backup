package tech.kayys.numou.backup.store.postgresql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Objects;
import javax.sql.DataSource;
import tech.kayys.numou.backup.domain.IdempotencyScope;
import tech.kayys.numou.backup.spi.IdempotencyStore;
import tech.kayys.numou.backup.spi.IdempotencyStoreException;

/**
 * PostgreSQL implementation of the durable idempotency contract.
 *
 * <p>Claims are serialized by a unique key and SELECT FOR UPDATE. The fencing
 * token is monotonically incremented whenever an expired lease is reclaimed.
 * Use the migration in db/migration before constructing this adapter.</p>
 */
public final class JdbcIdempotencyStore implements IdempotencyStore {
    private static final String INSERT = """
            INSERT INTO numou_backup_idempotency
              (tenant_id, operation_type, idempotency_key, claimant_id, request_fingerprint, status,
               fencing_token, lease_expires_at, record_expires_at, completed_operation_id, updated_at)
            VALUES (?, ?, ?, ?, ?, 'IN_PROGRESS', 1, ?, ?, NULL, ?)
            ON CONFLICT (tenant_id, operation_type, idempotency_key) DO NOTHING
            """;
    private static final String SELECT_FOR_UPDATE = """
            SELECT request_fingerprint, status, fencing_token, lease_expires_at,
                   record_expires_at, completed_operation_id
              FROM numou_backup_idempotency
             WHERE tenant_id = ? AND operation_type = ? AND idempotency_key = ?
             FOR UPDATE
            """;

    private final DataSource dataSource;

    public JdbcIdempotencyStore(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public ClaimResult claim(ClaimRequest request) throws IdempotencyStoreException {
        Objects.requireNonNull(request, "request must not be null");
        Instant leaseUntil = request.now().plus(request.leaseDuration());
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int inserted;
                try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
                    bindScope(statement, 1, request.scope());
                    statement.setString(3, request.key().value());
                    statement.setObject(4, request.claimantId());
                    statement.setString(5, request.fingerprint().value());
                    statement.setTimestamp(6, Timestamp.from(leaseUntil));
                    statement.setTimestamp(7, Timestamp.from(request.expiresAt()));
                    statement.setTimestamp(8, Timestamp.from(request.now()));
                    inserted = statement.executeUpdate();
                }
                if (inserted == 1) {
                    connection.commit();
                    return new ClaimResult(ClaimStatus.CLAIMED, 1L, leaseUntil, null);
                }

                ClaimResult result;
                try (PreparedStatement statement = connection.prepareStatement(SELECT_FOR_UPDATE)) {
                    bindScope(statement, 1, request.scope());
                    statement.setString(3, request.key().value());
                    try (ResultSet row = statement.executeQuery()) {
                        if (!row.next()) throw new SQLException("idempotency row disappeared during claim");
                        String fingerprint = row.getString("request_fingerprint");
                        String status = row.getString("status");
                        long currentFence = row.getLong("fencing_token");
                        Instant currentLease = row.getTimestamp("lease_expires_at").toInstant();
                        Instant recordExpiry = row.getTimestamp("record_expires_at").toInstant();
                        String completedOperationId = row.getString("completed_operation_id");

                        if (!fingerprint.equals(request.fingerprint().value()) && recordExpiry.isAfter(request.now())) {
                            result = new ClaimResult(ClaimStatus.FINGERPRINT_CONFLICT, currentFence, currentLease, null);
                        } else if (recordExpiry.isAfter(request.now())
                                && "COMPLETED".equals(status)) {
                            result = new ClaimResult(ClaimStatus.REPLAY, currentFence, currentLease, completedOperationId);
                        } else if (recordExpiry.isAfter(request.now())
                                && currentLease.isAfter(request.now())) {
                            result = new ClaimResult(ClaimStatus.IN_PROGRESS, currentFence, currentLease, null);
                        } else {
                            long nextFence = Math.addExact(currentFence, 1L);
                            try (PreparedStatement update = connection.prepareStatement("""
                                    UPDATE numou_backup_idempotency
                                       SET claimant_id = ?, request_fingerprint = ?, status = 'IN_PROGRESS',
                                           fencing_token = ?, lease_expires_at = ?, record_expires_at = ?,
                                           completed_operation_id = NULL, updated_at = ?
                                     WHERE tenant_id = ? AND operation_type = ? AND idempotency_key = ?
                                    """)) {
                                update.setObject(1, request.claimantId());
                                update.setString(2, request.fingerprint().value());
                                update.setLong(3, nextFence);
                                update.setTimestamp(4, Timestamp.from(leaseUntil));
                                update.setTimestamp(5, Timestamp.from(request.expiresAt()));
                                update.setTimestamp(6, Timestamp.from(request.now()));
                                update.setString(7, request.scope().tenantId());
                                update.setString(8, request.scope().operationType());
                                update.setString(9, request.key().value());
                                if (update.executeUpdate() != 1) throw new SQLException("failed to reclaim idempotency claim");
                            }
                            result = new ClaimResult(ClaimStatus.CLAIMED, nextFence, leaseUntil, null);
                        }
                    }
                }
                connection.commit();
                return result;
            } catch (Exception exception) {
                rollback(connection, exception);
                throw exception;
            }
        } catch (Exception exception) {
            throw new IdempotencyStoreException("Unable to claim idempotency key", exception);
        }
    }

    @Override
    public void renew(LeaseRenewal renewal) throws IdempotencyStoreException {
        Objects.requireNonNull(renewal, "renewal must not be null");
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE numou_backup_idempotency
                        SET lease_expires_at = ?, updated_at = ?
                      WHERE tenant_id = ? AND operation_type = ? AND idempotency_key = ?
                        AND request_fingerprint = ? AND fencing_token = ?
                        AND status = 'IN_PROGRESS' AND lease_expires_at > ?
                        AND lease_expires_at < ? AND record_expires_at > ?
                     """)) {
            statement.setTimestamp(1, Timestamp.from(renewal.newLeaseExpiresAt()));
            statement.setTimestamp(2, Timestamp.from(renewal.renewedAt()));
            statement.setString(3, renewal.scope().tenantId());
            statement.setString(4, renewal.scope().operationType());
            statement.setString(5, renewal.key().value());
            statement.setString(6, renewal.fingerprint().value());
            statement.setLong(7, renewal.fencingToken());
            statement.setTimestamp(8, Timestamp.from(renewal.renewedAt()));
            statement.setTimestamp(9, Timestamp.from(renewal.newLeaseExpiresAt()));
            statement.setTimestamp(10, Timestamp.from(renewal.renewedAt()));
            if (statement.executeUpdate() != 1) {
                throw new IdempotencyStoreException("Lease renewal rejected: claim is stale, expired, or no longer owned");
            }
        } catch (SQLException exception) {
            throw new IdempotencyStoreException("Unable to renew idempotency lease", exception);
        }
    }

    @Override
    public void complete(Completion completion) throws IdempotencyStoreException {
        Objects.requireNonNull(completion, "completion must not be null");
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE numou_backup_idempotency
                        SET status = 'COMPLETED', completed_operation_id = ?, updated_at = ?
                      WHERE tenant_id = ? AND operation_type = ? AND idempotency_key = ?
                        AND request_fingerprint = ? AND fencing_token = ?
                        AND status = 'IN_PROGRESS' AND lease_expires_at > ? AND record_expires_at > ?
                     """)) {
            statement.setString(1, completion.operationId());
            statement.setTimestamp(2, Timestamp.from(completion.completedAt()));
            statement.setString(3, completion.scope().tenantId());
            statement.setString(4, completion.scope().operationType());
            statement.setString(5, completion.key().value());
            statement.setString(6, completion.fingerprint().value());
            statement.setLong(7, completion.fencingToken());
            statement.setTimestamp(8, Timestamp.from(completion.completedAt()));
            statement.setTimestamp(9, Timestamp.from(completion.completedAt()));
            if (statement.executeUpdate() != 1) {
                throw new IdempotencyStoreException("Completion rejected: claim is stale, expired, or no longer owned");
            }
        } catch (SQLException exception) {
            throw new IdempotencyStoreException("Unable to complete idempotency claim", exception);
        }
    }

    private static void bindScope(PreparedStatement statement, int start, IdempotencyScope scope) throws SQLException {
        statement.setString(start, scope.tenantId());
        statement.setString(start + 1, scope.operationType());
    }

    private static void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }
}
