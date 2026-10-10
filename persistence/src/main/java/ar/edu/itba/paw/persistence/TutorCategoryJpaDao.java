package ar.edu.itba.paw.persistence;

import java.util.Set;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.TutorCategory;

/**
 * Sole owner of {@code tutor_categories} for writes: reads and writes them.
 * {@code TutorDao} also reads this table, but only through a LEFT JOIN to
 * complete the {@code Tutor} entity it composes; it never writes it.
 */
@Repository
public class TutorCategoryJpaDao implements TutorCategoryDao {

    private static final String INSERT_CATEGORY =
            "INSERT INTO tutor_categories (tutor_id, category) VALUES (:tutorId, :category)";

    private static final String DELETE_CATEGORIES =
            "DELETE FROM tutor_categories WHERE tutor_id = :tutorId";

    @PersistenceContext
    private EntityManager em;

    @Override
    public void createCategories(final long tutorId, final Set<TutorCategory> categories) {
        if (categories == null || categories.isEmpty()) {
            return;
        }

        for (final TutorCategory category : categories) {
            em.createNativeQuery(INSERT_CATEGORY)
                    .setParameter("tutorId", tutorId)
                    .setParameter("category", category.name())
                    .executeUpdate();
        }
    }

    @Override
    public void updateCategories(final long tutorId, final Set<TutorCategory> categories) {
        em.createNativeQuery(DELETE_CATEGORIES)
                .setParameter("tutorId", tutorId)
                .executeUpdate();

        createCategories(tutorId, categories);
    }
}
