package ar.edu.itba.paw.persistence;

import java.util.Optional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageContent;

/**
 * Owner of the {@code images} table. Raw bytes live here rather than in the domain
 * entities that reference them, so no listing query ever loads blobs.
 */
public interface ImageDao {

    Image create(ImageContent content);

    Optional<Image> findById(long imageId);

    void delete(long imageId);
}
