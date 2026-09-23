package ar.edu.itba.paw.services;

import java.util.Locale;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;

public interface EmailService {

    void sendWelcomeEmail(User user);

    void sendReservationMadeTutorEmail(
            User student,
            User tutor,
            Reservation reservation);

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

    void sendReservationCancelledStudentEmail(
            User student,
            User tutor,
            Reservation reservation);

    void sendReservationCancelledTutorEmail(
            User student,
            User tutor,
            Reservation reservation);
}