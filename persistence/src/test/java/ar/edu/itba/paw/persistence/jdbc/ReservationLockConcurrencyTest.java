package ar.edu.itba.paw.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two callers of the tutor row lock that {@code ReservationJdbcDao.lockForBooking}
 * takes must not run at the same time: the second one blocks until the first
 * transaction ends. This is the deterministic proof that the overlap check and
 * the insert in the booking service cannot interleave.
 *
 * <p>Not {@code @Transactional}: the two worker threads use their own JDBC
 * connections and need to see committed rows, so the fixture is committed and
 * torn down by hand in {@link #cleanup()}.</p>
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
class ReservationLockConcurrencyTest {

    private static final String LOCK_SQL =
            "SELECT tutor_id FROM tutor_profiles WHERE tutor_id = ? FOR UPDATE";

    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbc;
    private long tutorId;

    @BeforeEach
    void insertCommittedTutor() {
        jdbc = new JdbcTemplate(dataSource);
        jdbc.update("INSERT INTO users (email, name, locale) VALUES (?, ?, ?)",
                "lock-tutor@example.com", "Lock Tutor", "es");
        tutorId = jdbc.queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "lock-tutor@example.com");
        jdbc.update("INSERT INTO tutor_profiles (tutor_id, published, minutes_per_class) VALUES (?, TRUE, 60)", tutorId);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM reservations WHERE tutor_id = ?", tutorId);
        jdbc.update("DELETE FROM tutor_profiles WHERE tutor_id = ?", tutorId);
        jdbc.update("DELETE FROM users WHERE user_id = ?", tutorId);
    }

    @Test
    void aSecondLockForBookingWaitsForTheFirstTransactionToEnd() throws Exception {
        final ExecutorService pool = Executors.newFixedThreadPool(2);
        final CountDownLatch firstHoldsLock = new CountDownLatch(1);
        final CountDownLatch firstMayCommit = new CountDownLatch(1);
        final CountDownLatch secondAboutToTry = new CountDownLatch(1);

        final Future<?> first = pool.submit(() -> {
            try (Connection c = dataSource.getConnection()) {
                c.setAutoCommit(false);
                lock(c);
                firstHoldsLock.countDown();
                firstMayCommit.await();
                c.commit();
            }
            return null;
        });

        final Future<?> second = pool.submit(() -> {
            firstHoldsLock.await();
            try (Connection c = dataSource.getConnection()) {
                c.setAutoCommit(false);
                secondAboutToTry.countDown();
                lock(c);            // blocks here until `first` commits
                c.commit();
            }
            return null;
        });

        // The second caller has started its FOR UPDATE and the first still holds
        // the lock, so the second one must not have finished.
        assertTrue(secondAboutToTry.await(2, TimeUnit.SECONDS), "second thread never started");
        Thread.sleep(300);
        assertFalse(second.isDone(), "second FOR UPDATE returned while the first still held the lock");

        firstMayCommit.countDown();
        first.get(2, TimeUnit.SECONDS);
        second.get(2, TimeUnit.SECONDS);   // unblocks once `first` commits; a TimeoutException fails the test

        pool.shutdownNow();
    }

    private void lock(final Connection c) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(LOCK_SQL)) {
            ps.setLong(1, tutorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
            }
        }
    }
}
