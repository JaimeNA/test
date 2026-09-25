package ar.edu.itba.paw.model.exceptions;

/** Two concurrent submissions from the same student raced past the existence check; only one review survives. */
public class ReviewAlreadyExistsException extends RuntimeException {

    private final long tutorId;
    private final long studentId;

    public ReviewAlreadyExistsException(final long tutorId, final long studentId) {
        super("Student " + studentId + " already reviewed tutor " + tutorId);
        this.tutorId = tutorId;
        this.studentId = studentId;
    }

    public long getTutorId() { return tutorId; }
    public long getStudentId() { return studentId; }
}
