package ar.edu.itba.paw.persistence;

import java.util.Optional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageFormat;

/**
 * Dueno de la tabla {@code images}. Los bytes viven aca y no en la entidad de
 * dominio que los usa, para que ningun listado los arrastre.
 */
public interface ImageDao {

    Image create(byte[] bytes, ImageFormat format);

    Optional<Image> findById(long imageId);
}
