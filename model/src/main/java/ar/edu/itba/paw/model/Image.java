package ar.edu.itba.paw.model;

import java.util.Objects;

/**
 * The bytes of a stored image. It lives in its own table: domain entities
 * keep only the id, never the binary.
 */
public class Image {

    private final long imageId;
    private final byte[] bytes;
    private final String contentType;

    public Image(final long imageId, final byte[] bytes, final String contentType) {
        this.imageId = imageId;
        this.bytes = bytes;
        this.contentType = contentType;
    }

    public long getImageId() { return imageId; }
    public byte[] getBytes() { return bytes; }
    public String getContentType() { return contentType; }

    public int getSizeBytes() { return bytes.length; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Image)) return false;
        return imageId == ((Image) o).imageId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(imageId);
    }

    @Override
    public String toString() {
        return "Image{id=" + imageId + ", contentType=" + contentType + "}";
    }
}
