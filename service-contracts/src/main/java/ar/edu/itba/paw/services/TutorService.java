package ar.edu.itba.paw.services;

import java.util.List;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.model.dto.TutorRecommendationCriteriaDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;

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
    Tutor publish(long userId, TutorPublicationDTO publication);

    /**
     * Page of published tutors matching the criteria. Filtering, ordering
     * and pagination are resolved in SQL.
     */
    PageDTO<Tutor> search(TutorSearchCriteriaDTO criteria);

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
    Tutor updateProfile(long tutorId, TutorPublicationDTO publication);

    /**
     * The tutors teaching the assistant's language, ranked by how many of the
     * other answers (level, modality, schedule, budget) they meet, with their
     * rating. Up to {@link TutorRecommendationCriteriaDTO#getLimit()} of them,
     * even if their affinity is 0: only the language filters.
     */
    List<TutorMatchDTO> recommend(TutorRecommendationCriteriaDTO criteria);
}
