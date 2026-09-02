package ar.edu.itba.paw.services;

import java.util.Locale;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;

public interface EmailService {

    // TODO: Delete
    void sendTestEmail();

    void sendWelcomeEmail(User user);

    void sendTutorReservationEmail(
            User student,
            User tutor,
            Reservation reservation);

    void sendStudentReservationEmail(
            User student,
            User tutor,
            Reservation reservation);
}