package ar.edu.itba.paw.model;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * The file a tutor uploaded as proof of level for one language they teach
 * (a PDF or an image). Same storage idea as {@link Image}: it lives in its own
 * table and {@link TutorLanguage} keeps only the id, so no tutor listing ever
 * loads the bytes. Not an {@link Image} because it is not one: a PDF served
 * from {@code /images} would be a lie.
 */
@Entity
@Table(name = "certificates")
public class Certificate {

    /** IDENTITY inserts the row on persist, so its id is ready for the language right away. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "certificate_id")
    private long certificateId;

    @Column(nullable = false)
    private byte[] bytes;

    @Column(name = "content_type", length = 100, nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    protected Certificate() {
        // For Hibernate.
    }

    public Certificate(final byte[] bytes, final String contentType) {
        this.bytes = bytes;
        this.contentType = contentType;
        this.sizeBytes = bytes.length;
    }

    public Certificate(final long certificateId, final byte[] bytes, final String contentType) {
        this(bytes, contentType);
        this.certificateId = certificateId;
    }

    public long getCertificateId() { return certificateId; }
    public byte[] getBytes() { return bytes; }
    public String getContentType() { return contentType; }
    public int getSizeBytes() { return sizeBytes; }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Certificate)) return false;
        return getCertificateId() == ((Certificate) o).getCertificateId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getCertificateId());
    }

    @Override
    public String toString() {
        return "Certificate{id=" + certificateId + ", contentType=" + contentType + "}";
    }
}
