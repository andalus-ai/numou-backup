package tech.kayys.numou.backup.store.postgresql;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.postgresql.ds.PGSimpleDataSource;
import tech.kayys.numou.backup.domain.IdempotencyKey;
import tech.kayys.numou.backup.domain.IdempotencyScope;
import tech.kayys.numou.backup.domain.RequestFingerprint;
import tech.kayys.numou.backup.spi.IdempotencyStore;

class JdbcIdempotencyStoreTest {
    private JdbcIdempotencyStore store;

    @BeforeEach
    void setUp() throws Exception {
        String url = System.getenv("NUMOU_BACKUP_TEST_JDBC_URL");
        Assumptions.assumeTrue(url != null && !url.isBlank(), "PostgreSQL integration database is not configured");
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setUrl(url);
        dataSource.setUser(System.getenv().getOrDefault("NUMOU_BACKUP_TEST_DB_USER", "postgres"));
        dataSource.setPassword(System.getenv().getOrDefault("NUMOU_BACKUP_TEST_DB_PASSWORD", "postgres"));
        store = new JdbcIdempotencyStore(dataSource);
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            try (var migration = getClass().getResourceAsStream("/db/migration/V1__create_backup_idempotency.sql")) {
                assertNotNull(migration, "migration resource must exist");
                statement.execute(new String(migration.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            }
        }
    }

    @Test
    void persistsCompletionAndReplaysAcrossStoreInstances() throws Exception {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var scope = scope();
        var key = key();
        var fingerprint = fingerprint("a");
        var claim = store.claim(request(scope, key, fingerprint, now, Duration.ofMinutes(2)));
        assertEquals(IdempotencyStore.ClaimStatus.CLAIMED, claim.status());
        store.complete(new IdempotencyStore.Completion(scope, key, fingerprint, claim.fencingToken(),
                "backup-execution-42", now.plusSeconds(1)));

        var anotherStore = new JdbcIdempotencyStore(dataSource());
        var replay = anotherStore.claim(request(scope, key, fingerprint, now.plusSeconds(2), Duration.ofMinutes(2)));
        assertEquals(IdempotencyStore.ClaimStatus.REPLAY, replay.status());
        assertEquals("backup-execution-42", replay.completedOperationId());
    }

    @Test
    void conflictsWhenSameKeyHasDifferentRequestFingerprint() throws Exception {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var scope = scope();
        var key = key();
        store.claim(request(scope, key, fingerprint("a"), now, Duration.ofMinutes(2)));
        var conflict = store.claim(request(scope, key, fingerprint("b"), now.plusSeconds(1), Duration.ofMinutes(2)));
        assertEquals(IdempotencyStore.ClaimStatus.FINGERPRINT_CONFLICT, conflict.status());
    }

    @Test
    void reclaimsExpiredLeaseWithHigherFenceAndRejectsStaleWorker() throws Exception {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var scope = scope();
        var key = key();
        var fingerprint = fingerprint("a");
        var first = store.claim(request(scope, key, fingerprint, now, Duration.ofSeconds(30)));
        var second = store.claim(request(scope, key, fingerprint, now.plusSeconds(31), Duration.ofSeconds(30)));
        assertEquals(IdempotencyStore.ClaimStatus.CLAIMED, second.status());
        assertTrue(second.fencingToken() > first.fencingToken());
        assertThrows(Exception.class, () -> store.renew(new IdempotencyStore.LeaseRenewal(
                scope, key, fingerprint, first.fencingToken(), now.plusSeconds(32), now.plusSeconds(90))));
        assertThrows(Exception.class, () -> store.complete(new IdempotencyStore.Completion(
                scope, key, fingerprint, first.fencingToken(), "stale-execution", now.plusSeconds(32))));
        store.renew(new IdempotencyStore.LeaseRenewal(scope, key, fingerprint, second.fencingToken(),
                now.plusSeconds(32), now.plusSeconds(90)));
        store.complete(new IdempotencyStore.Completion(scope, key, fingerprint, second.fencingToken(),
                "current-execution", now.plusSeconds(33)));
    }

    @Test
    void concurrentClaimsProduceOnlyOneOwner() throws Exception {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var scope = scope();
        var key = key();
        var fingerprint = fingerprint("c");
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> store.claim(request(scope, key, fingerprint, now, Duration.ofMinutes(1))));
            var second = executor.submit(() -> new JdbcIdempotencyStore(dataSource())
                    .claim(request(scope, key, fingerprint, now, Duration.ofMinutes(1))));
            var a = first.get(10, TimeUnit.SECONDS);
            var b = second.get(10, TimeUnit.SECONDS);
            assertEquals(1, java.util.stream.Stream.of(a, b)
                    .filter(result -> result.status() == IdempotencyStore.ClaimStatus.CLAIMED).count());
            assertEquals(1, java.util.stream.Stream.of(a, b)
                    .filter(result -> result.status() == IdempotencyStore.ClaimStatus.IN_PROGRESS).count());
        }
    }

    private PGSimpleDataSource dataSource() {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setUrl(System.getenv("NUMOU_BACKUP_TEST_JDBC_URL"));
        ds.setUser(System.getenv().getOrDefault("NUMOU_BACKUP_TEST_DB_USER", "postgres"));
        ds.setPassword(System.getenv().getOrDefault("NUMOU_BACKUP_TEST_DB_PASSWORD", "postgres"));
        return ds;
    }

    private static IdempotencyStore.ClaimRequest request(IdempotencyScope scope, IdempotencyKey key,
            RequestFingerprint fingerprint, Instant now, Duration lease) {
        return new IdempotencyStore.ClaimRequest(scope, key, fingerprint, UUID.randomUUID(), lease,
                now, now.plus(Duration.ofDays(3)));
    }

    private static IdempotencyScope scope() {
        return new IdempotencyScope("tenant-" + UUID.randomUUID(), "backup.create");
    }

    private static IdempotencyKey key() { return new IdempotencyKey("request-" + UUID.randomUUID()); }

    private static RequestFingerprint fingerprint(String suffix) {
        return new RequestFingerprint("sha256:" + suffix.repeat(64));
    }
}
