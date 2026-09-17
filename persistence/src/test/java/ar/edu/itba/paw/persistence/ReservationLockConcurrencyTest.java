package ar.edu.itba.paw.persistence;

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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two callers of {@link ReservationJdbcDao#lockForBooking} must not run at
 * the same time: the second one blocks until the first transaction ends.
 * This is the deterministic proof that the overlap check and the insert in
 * the booking service cannot interleave.
 *
 * <p>This test invokes {@code lockForBooking} twice on purpose: the two
 * concurrent calls to the same method are the behaviour under test, not
 * setup. Each worker runs it inside its own {@link TransactionTemplate},
 * which is how the lock is held and released in production.</p>
 *
 * <p>Not {@code @Transactional}: the two worker threads use their own JDBC
 * connections and need to see committed rows, so the fixture is committed and
 * torn down by hand in {@link #cleanup()}.</p>
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
class ReservationLockConcurrencyTest {

    @Autowired
    private ReservationJdbcDao reservationDao;

    @Autowired
    private PlatformTransactionManager transactionManager;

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
        final TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        final CountDownLatch firstHoldsLock = new CountDownLatch(1);
        final CountDownLatch firstMayCommit = new CountDownLatch(1);
        final CountDownLatch secondAboutToTry = new CountDownLatch(1);

        final Future<?> first = pool.submit(() -> transaction.execute(status -> {
            reservationDao.lockForBooking(tutorId);
            firstHoldsLock.countDown();
            awaitQuietly(firstMayCommit);
            return null;
        }));

        final Future<?> second = pool.submit(() -> {
            awaitQuietly(firstHoldsLock);
            return transaction.execute(status -> {
                secondAboutToTry.countDown();
                reservationDao.lockForBooking(tutorId);   // blocks here until `first` commits
                return null;
            });
        });

        // The second caller has started its FOR UPDATE and the first still holds
        // the lock, so the second one must not have finished.
        assertTrue(secondAboutToTry.await(2, TimeUnit.SECONDS), "second thread never started");
        Thread.sleep(300);
        assertFalse(second.isDone(), "second lockForBooking returned while the first still held the lock");

        firstMayCommit.countDown();
        first.get(2, TimeUnit.SECONDS);
        second.get(2, TimeUnit.SECONDS);   // unblocks once `first` commits; a TimeoutException fails the test

        pool.shutdownNow();
    }

    private static void awaitQuietly(final CountDownLatch latch) {
        try {
            latch.await();
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
