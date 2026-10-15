package ar.edu.itba.paw.persistence;

import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.ImageContentDTO;

@Repository
public class ImageJpaDao implements ImageDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Image create(final ImageContentDTO content) {
        final Image image = new Image(content.getBytes(), content.getContentType());
        em.persist(image);
        return image;
    }

    @Override
    public Optional<Image> findById(final long imageId) {
        return Optional.ofNullable(em.find(Image.class, imageId));
    }

    /** A bulk delete: {@code em.remove} would first load the image, bytes included. */
    @Override
    public void delete(final long imageId) {
        em.createQuery("DELETE FROM Image i WHERE i.imageId = :imageId")
                .setParameter("imageId", imageId)
                .executeUpdate();
    }
}
