package ar.edu.itba.paw.model;

/**
 * What the "my classes" screen paints: the classes the user booked as a
 * student and the ones booked with them as a tutor, each side paginated on
 * its own.
 */
public final class UserClasses {

    private final Page<ReservationWithCounterpart> studentClasses;
    private final Page<ReservationWithCounterpart> tutorClasses;

    public UserClasses(final Page<ReservationWithCounterpart> studentClasses,
                       final Page<ReservationWithCounterpart> tutorClasses) {
        this.studentClasses = studentClasses;
        this.tutorClasses = tutorClasses;
    }

    public Page<ReservationWithCounterpart> getStudentClasses() {
        return studentClasses;
    }

    public Page<ReservationWithCounterpart> getTutorClasses() {
        return tutorClasses;
    }
}
