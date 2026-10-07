package ar.edu.itba.paw.model;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * The bytes of a stored image. It lives in its own table: domain entities
 * keep only the id, never the binary.
 */
@Entity
@Table(name = "images")
public class Image {

    /**
     * IDENTITY inserts the row on persist instead of at flush: the users row,
     * still written through JDBC in the same transaction, references it right
     * after, and JDBC does not trigger a Hibernate flush.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_id")
    private long imageId;

    @Column(nullable = false)
    private byte[] bytes;

    @Column(name = "content_type", length = 100, nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    protected Image() {
        // For Hibernate.
    }

    public Image(final byte[] bytes, final String contentType) {
        this.bytes = bytes;
        this.contentType = contentType;
        this.sizeBytes = bytes.length;
    }

    public Image(final long imageId, final byte[] bytes, final String contentType) {
        this(bytes, contentType);
        this.imageId = imageId;
    }

    public long getImageId() { return imageId; }
    public byte[] getBytes() { return bytes; }
    public String getContentType() { return contentType; }
    public int getSizeBytes() { return sizeBytes; }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Image)) return false;
        return getImageId() == ((Image) o).getImageId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getImageId());
    }

    @Override
    public String toString() {
        return "Image{id=" + imageId + ", contentType=" + contentType + "}";
    }
}
