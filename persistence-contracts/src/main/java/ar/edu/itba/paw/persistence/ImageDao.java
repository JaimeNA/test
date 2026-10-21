package ar.edu.itba.paw.persistence;

import java.util.Optional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.FileContentDTO;

/**
 * Owner of the {@code images} table. Raw bytes live here rather than in the domain
 * entities that reference them, so no listing query ever loads blobs.
 */
public interface ImageDao {

    Image create(FileContentDTO content);

    Optional<Image> findById(long imageId);

    void delete(long imageId);
}
