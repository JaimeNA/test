package ar.edu.itba.paw.services.exceptions;

/** No existe la imagen pedida. Se mapea a 404, nunca a un placeholder. */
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
