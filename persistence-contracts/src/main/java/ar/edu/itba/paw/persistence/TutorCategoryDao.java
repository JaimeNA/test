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

    /** Inserts all of the tutor's categories in a single batch statement; an empty set inserts nothing. */
    void createCategories(long tutorId, Set<TutorCategory> categories);

    /**
     * Atomic replacement (DELETE + INSERT batch) of the tutor's categories; an
     * empty set leaves the tutor with none. Nothing references
     * {@code tutor_categories} from outside, so deleting them is safe.
     */
    void updateCategories(long tutorId, Set<TutorCategory> categories);
}
