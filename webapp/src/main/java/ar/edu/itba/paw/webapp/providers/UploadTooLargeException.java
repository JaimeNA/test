package ar.edu.itba.paw.webapp.providers;

/** An upload {@link UploadSizeFilter} refused: too big, or of a size it did not declare. */
public class UploadTooLargeException extends RuntimeException {

    private final boolean lengthMissing;

    public UploadTooLargeException(final boolean lengthMissing) {
        super(lengthMissing ? "Upload without Content-Length" : "Upload above the request limit");
        this.lengthMissing = lengthMissing;
    }

    /** The request did not say how big it is, so it cannot be bounded before reading it. */
    public boolean isLengthMissing() { return lengthMissing; }
}
