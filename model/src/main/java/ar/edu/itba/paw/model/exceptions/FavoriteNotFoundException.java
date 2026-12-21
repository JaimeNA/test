package ar.edu.itba.paw.model.exceptions;

/** The student did not mark that tutor as favorite. Mapped to a 404. */
public class FavoriteNotFoundException extends RuntimeException {

    private final long studentId;
    private final long tutorId;

    public FavoriteNotFoundException(final long studentId, final long tutorId) {
        super("Student " + studentId + " did not favorite tutor " + tutorId);
        this.studentId = studentId;
        this.tutorId = tutorId;
    }

    public long getStudentId() { return studentId; }
    public long getTutorId() { return tutorId; }
}
