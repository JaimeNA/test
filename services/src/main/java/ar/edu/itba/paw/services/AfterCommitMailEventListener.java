package ar.edu.itba.paw.services;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends a queued {@link AfterCommitMailEvent} once, and only once, the
 * transaction that published it has committed. {@code @Async} on top of
 * {@code @TransactionalEventListener} is what keeps the request thread from
 * waiting on the mail server: the listener itself, not {@code EmailService},
 * is now the single place deciding when a mail goes out asynchronously.
 *
 * <p>Default {@code fallbackExecution = false} is correct here: every event
 * this class receives is published from inside a {@code @Transactional}
 * write, so there is always a transaction to wait for. An event published
 * with none active would otherwise be silently dropped instead of sent.</p>
 */
@Component
class AfterCommitMailEventListener {

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAfterCommit(final AfterCommitMailEvent event) {
        event.send();
    }
}
