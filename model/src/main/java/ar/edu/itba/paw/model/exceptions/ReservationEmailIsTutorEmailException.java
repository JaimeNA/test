package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** A tutor cannot book a class with themselves. */
public class ReservationEmailIsTutorEmailException extends ReservationRejectedException {

    public ReservationEmailIsTutorEmailException(final long tutorId) {
        super("The student email is the email of tutor " + tutorId + ".",
                tutorId, ReservationRejection.EMAIL_IS_TUTOR);
    }
}
