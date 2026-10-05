package ar.edu.itba.paw.model.exceptions;

/** The student never had a CONFIRMED class with this tutor whose time already passed. */
public class ReviewNotAllowedException extends RuntimeException {

    private final long studentId;
    private final long tutorId;

    public ReviewNotAllowedException(final long studentId, final long tutorId) {
        super("Student " + studentId + " has no completed class with tutor " + tutorId);
        this.studentId = studentId;
        this.tutorId = tutorId;
    }

    public long getStudentId() { return studentId; }
    public long getTutorId() { return tutorId; }
}
