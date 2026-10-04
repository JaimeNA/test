package ar.edu.itba.paw.model.exceptions;

/** The requested image does not exist. Mapped to a 404, never to a placeholder. */
public class ImageNotFoundException extends RuntimeException {

    private final long imageId;

    public ImageNotFoundException(final long imageId) {
        super("No existe la imagen pedida");
        this.imageId = imageId;
    }

    public long getImageId() {
        return imageId;
    }
}
