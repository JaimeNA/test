package ar.edu.itba.paw.model;

import java.util.Objects;

/**
 * Los bytes de una imagen ya almacenada. Vive en su propia tabla: las
 * entidades de dominio guardan solo el id, nunca el binario.
 */
public class Image {

    private final long imageId;
    private final byte[] bytes;
    private final ImageFormat format;

    public Image(final long imageId, final byte[] bytes, final ImageFormat format) {
        this.imageId = imageId;
        this.bytes = bytes;
        this.format = format;
    }

    public long getImageId() { return imageId; }
    public byte[] getBytes() { return bytes; }
    public ImageFormat getFormat() { return format; }

    public String getContentType() { return format.getContentType(); }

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
        return "Image{id=" + imageId + ", format=" + format + "}";
    }
}
