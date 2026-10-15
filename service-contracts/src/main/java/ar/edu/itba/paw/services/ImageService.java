package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.ImageContentDTO;

public interface ImageService {

    /**
     * Stores an image. Its content type was already detected from the bytes by
     * whoever received the upload; it is stored as given.
     */
    Image store(ImageContentDTO content);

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
