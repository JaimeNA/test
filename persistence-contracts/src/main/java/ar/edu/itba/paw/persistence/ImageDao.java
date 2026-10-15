package ar.edu.itba.paw.persistence;

import java.util.Optional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.ImageContentDTO;

/**
 * Owner of the {@code images} table. Raw bytes live here rather than in the domain
 * entities that reference them, so no listing query ever loads blobs.
 */
public interface ImageDao {

    Image create(ImageContentDTO content);

    Optional<Image> findById(long imageId);

    void delete(long imageId);
}
