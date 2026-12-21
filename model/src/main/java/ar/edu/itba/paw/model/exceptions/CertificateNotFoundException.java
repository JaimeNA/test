package ar.edu.itba.paw.model.exceptions;

/**
 * No offered language holds that certificate: it does not exist, or it was replaced or removed.
 * Mapped to a 404.
 */
public class CertificateNotFoundException extends RuntimeException {

    private final long certificateId;

    public CertificateNotFoundException(final long certificateId) {
        super("No offered language holds certificate " + certificateId + ".");
        this.certificateId = certificateId;
    }

    public long getCertificateId() {
        return certificateId;
    }
}
