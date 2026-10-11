package ar.edu.itba.paw.persistence;

import java.util.Set;

import ar.edu.itba.paw.model.TutorCategory;

/**
 * Sole owner of {@code tutor_categories} for writes: reads and writes them.
 * {@code TutorDao} also reads this table, but only through a LEFT JOIN to
 * complete the {@code Tutor} entity it composes (the documented exception in
 * AGENTS.md for a DAO touching a table it does not own); it never writes it.
 */
public interface TutorCategoryDao {

    /** Stores the tutor's categories; an empty set stores nothing. */
    void createCategories(long tutorId, Set<TutorCategory> categories);

    /**
     * Replaces the tutor's categories; an empty set leaves the tutor with
     * none. Nothing references
     * {@code tutor_categories} from outside, so deleting them is safe.
     */
    void updateCategories(long tutorId, Set<TutorCategory> categories);
}
