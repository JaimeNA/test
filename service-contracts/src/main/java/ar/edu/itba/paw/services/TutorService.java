package ar.edu.itba.paw.services;

import java.util.List;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorMatch;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.TutorRecommendationCriteria;
import ar.edu.itba.paw.model.TutorSearchCriteria;

public interface TutorService {

    /**
     * Publishes a tutor profile for the authenticated user: grants
     * ROLE_TUTOR, stores the photo if one came, and creates the profile with
     * its languages and weekly availability. All in a single transaction: the
     * profile ends up complete, or not created at all.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException
     *                                                                          if
     *                                                                          there
     *                                                                          is
     *                                                                          no
     *                                                                          user
     *                                                                          with
     *                                                                          that
     *                                                                          id.
     * @throws ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException
     *                                                                          if
     *                                                                          the
     *                                                                          tutor
     *                                                                          is
     *                                                                          in-person
     *                                                                          and
     *                                                                          the
     *                                                                          chosen
     *                                                                          neighborhood
     *                                                                          is
     *                                                                          not
     *                                                                          in
     *                                                                          the
     *                                                                          catalog.
     * @throws ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException
     *                                                                          if
     *                                                                          the
     *                                                                          same
     *                                                                          language
     *                                                                          appears
     *                                                                          more
     *                                                                          than
     *                                                                          once
     *                                                                          in
     *                                                                          the
     *                                                                          publication.
     * @throws ar.edu.itba.paw.model.exceptions.TooManyCategoriesException
     *                                                                          if
     *                                                                          the
     *                                                                          publication
     *                                                                          chooses
     *                                                                          more
     *                                                                          categories
     *                                                                          than
     *                                                                          {@code
     *                                                                          TutorCategory.MAX_PER_TUTOR}.
     */
    Tutor publish(long userId, TutorPublication publication);

    /**
     * Page of published tutors matching the criteria. Filtering, ordering
     * and pagination are resolved in SQL.
     */
    Page<Tutor> search(TutorSearchCriteria criteria);

    /**
     * The published profile with that id, with its languages and availability.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *                                                                 if there is
     *                                                                 no published
     *                                                                 tutor with
     *                                                                 that id.
     */
    Tutor getPublishedById(long tutorId);

    /**
     * Replaces presentation, modalities, neighborhood, languages+prices,
     * availability and photo of an already published profile, in a single
     * transaction. The photo: if {@code publication} does not carry a new
     * one, the profile keeps the one it already had.
     *
     * <p>
     * Ownership (that the principal owns {@code tutorId}) is not checked
     * here: the security configuration already guarantees it (AGENTS.md,
     * "the service does not re-check what the security configuration already
     * guarantees").
     * </p>
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *                                                                          if
     *                                                                          there
     *                                                                          is
     *                                                                          no
     *                                                                          published
     *                                                                          tutor
     *                                                                          with
     *                                                                          that
     *                                                                          id.
     * @throws ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException
     *                                                                          if
     *                                                                          the
     *                                                                          tutor
     *                                                                          is
     *                                                                          in-person
     *                                                                          and
     *                                                                          the
     *                                                                          chosen
     *                                                                          neighborhood
     *                                                                          is
     *                                                                          not
     *                                                                          in
     *                                                                          the
     *                                                                          catalog.
     * @throws ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException
     *                                                                          if
     *                                                                          the
     *                                                                          same
     *                                                                          language
     *                                                                          appears
     *                                                                          more
     *                                                                          than
     *                                                                          once
     *                                                                          in
     *                                                                          the
     *                                                                          publication.
     * @throws ar.edu.itba.paw.model.exceptions.TooManyCategoriesException
     *                                                                          if
     *                                                                          the
     *                                                                          publication
     *                                                                          chooses
     *                                                                          more
     *                                                                          categories
     *                                                                          than
     *                                                                          {@code
     *                                                                          TutorCategory.MAX_PER_TUTOR}.
     */
    Tutor updateProfile(long tutorId, TutorPublication publication);

    /**
     * The tutors teaching the assistant's language, ranked by how many of the
     * other answers (level, modality, schedule, budget) they meet, with their
     * rating. Up to {@link TutorRecommendationCriteria#getLimit()} of them,
     * even if their affinity is 0: only the language filters.
     */
    List<TutorMatch> recommend(TutorRecommendationCriteria criteria);
}
