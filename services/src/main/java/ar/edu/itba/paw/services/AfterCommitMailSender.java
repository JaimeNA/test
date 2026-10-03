package ar.edu.itba.paw.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Defers a mail send until the current transaction commits, then hands it
 * to {@link AsyncMailSender} so the request thread never waits on SMTP.
 *
 * <p>Calling {@link #sendAfterCommit} is only valid from inside a
 * {@code @Transactional} method: {@code registerSynchronization} throws
 * {@code IllegalStateException} if there is no active transaction. Every
 * caller in this codebase is such a method. If the transaction rolls back,
 * Spring never calls {@code afterCommit()}, so the mail never goes out.</p>
 */
@Component
class AfterCommitMailSender {

    private final AsyncMailSender asyncMailSender;

    @Autowired
    public AfterCommitMailSender(final AsyncMailSender asyncMailSender) {
        this.asyncMailSender = asyncMailSender;
    }

    public void sendAfterCommit(final Runnable mail) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                asyncMailSender.send(mail);
            }
        });
    }
}
