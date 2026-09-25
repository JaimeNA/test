package ar.edu.itba.paw.services;

/**
 * Wraps a single {@code EmailService} call that a transactional service
 * method wants sent, but only once its own transaction actually commits.
 *
 * <p>Publishing this instead of calling {@code EmailService} straight away
 * is what keeps a mail from going out for a write that a later step in the
 * same transaction rolls back (e.g. a "your class was cancelled" notice for
 * a cancellation that never happened). {@link AfterCommitMailEventListener}
 * is the only place that runs {@link #send()}, and only after commit.</p>
 */
final class AfterCommitMailEvent {

    private final Runnable send;

    AfterCommitMailEvent(final Runnable send) {
        this.send = send;
    }

    void send() {
        send.run();
    }
}
