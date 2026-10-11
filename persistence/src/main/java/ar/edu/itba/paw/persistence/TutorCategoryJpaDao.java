package ar.edu.itba.paw.persistence;

import java.util.Optional;
import java.util.Set;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;

/**
 * Sole owner of {@code tutor_categories} for writes. The table is mapped as
 * the categories of {@link Tutor}, so the writes change that set on the
 * managed tutor and Hibernate writes it at flush: a statement of its own
 * would leave a tutor this transaction already loaded with the old
 * categories. {@code TutorDao} only reads them. Like the statements they
 * replace, they do nothing for an unknown tutor.
 */
@Repository
public class TutorCategoryJpaDao implements TutorCategoryDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void createCategories(final long tutorId, final Set<TutorCategory> categories) {
        if (categories == null || categories.isEmpty()) {
            return;
        }
        updateCategories(tutorId, categories);
    }

    @Override
    public void updateCategories(final long tutorId, final Set<TutorCategory> categories) {
        Optional.ofNullable(em.find(Tutor.class, tutorId))
                .ifPresent(tutor -> tutor.replaceCategories(categories));
    }
}
