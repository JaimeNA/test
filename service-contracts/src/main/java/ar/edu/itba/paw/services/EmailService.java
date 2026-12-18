package ar.edu.itba.paw.services;


import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;

public interface EmailService {

    /**
     * @param studentGoal why the student wants to learn the reservation's
     *                    language, as they wrote it on their profile; null
     *                    when they never set one for that language.
     */
    void sendReservationMadeTutorEmail(
            User student,
            User tutor,
            Reservation reservation,
            String studentGoal);

    void sendReservationMadeTutorEmail(
            User student,
            User tutor,
            RecurringReservation recurringReservation,
            String studentGoal);

    void sendReminderEmail(
        Reservation reservation,
        User recipient, 
        User otherParty);

    void sendReminderEmail(
        RecurringReservation recurringReservation,
        User recipient, 
        User otherParty);

    void sendAdminAssignedEmail(
        User recipient);

    /** Tells a tutor that the certificate they uploaded for that language was rejected and removed. */
    void sendCertificateRejectedEmail(User tutor, Language language);

    /**
     * Tells the student their booking request was accepted, with the
     * tutor's contact details so they can coordinate the class. The only
     * mail a reservation triggers before this one is a cancellation: booking
     * itself is silent, the student sees it as PENDING in their "my classes"
     * tab until the tutor decides.
     */
    void sendReservationConfirmedStudentEmail(
            User student,
            User tutor,
            Reservation reservation);

    void sendReservationConfirmedStudentEmail(
            User student,
            User tutor,
            RecurringReservation recurringReservation);

    void sendReservationCancelledStudentEmail(
            User student,
            User tutor,
            Reservation reservation);

    void sendReservationCancelledStudentEmail(
            User student,
            User tutor,
            RecurringReservation recurringReservation);

    void sendReservationCancelledTutorEmail(
            User student,
            User tutor,
            Reservation reservation);

    void sendReservationCancelledTutorEmail(
            User student,
            User tutor,
            RecurringReservation recurringReservation);

    void sendChangePasswordEmail(User user, String resetToken);
    
    void sendVerificationEmail(User user, String resetToken);

	void sendReviewReceivedEmail(User tutor, User student, int rating, String comment);

}