package ar.edu.itba.paw.services;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Runs a mail send on the async executor. This is the only {@code @Async}
 * method in the mail-sending path, and it must only ever be called from a
 * *different* bean (see {@link AfterCommitMailSender}): a call via
 * {@code this} skips the proxy that makes {@code @Async} take effect, and
 * would run the mail synchronously on the caller's thread instead.
 */
@Component
class AsyncMailSender {

    @Async
    public void send(final Runnable mail) {
        mail.run();
    }
}
