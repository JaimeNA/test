package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.Image;

public interface ImageService {

    /**
     * Stores the raw bytes of an image. The format is detected from the magic bytes,
     * not the client-declared Content-Type.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UnsupportedImageFormatException
     *         if the bytes are not an accepted image format.
     */
    Image store(byte[] bytes);

    /**
     * @throws ar.edu.itba.paw.model.exceptions.ImageNotFoundException
     *         if no image exists with that id.
     */
    Image getById(long imageId);

    /**
     * Deletes the image by its identifier.
     */
    void delete(long imageId);
}
