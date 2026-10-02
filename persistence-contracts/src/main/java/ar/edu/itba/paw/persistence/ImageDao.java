package ar.edu.itba.paw.persistence;

import java.util.Optional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageFormat;

/**
 * Owner of the {@code images} table. Raw bytes live here rather than in the domain
 * entities that reference them, so no listing query ever loads blobs.
 */
public interface ImageDao {

    Image create(byte[] bytes, ImageFormat format);

    Optional<Image> findById(long imageId);

    void delete(long imageId);
}
