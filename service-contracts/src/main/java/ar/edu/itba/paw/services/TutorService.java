package ar.edu.itba.paw.services;

import java.util.List;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.PendingCertificateDTO;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.model.dto.TutorRecommendationCriteriaDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.User;

public interface TutorService {

    /**
     * Publishes a tutor profile for the authenticated user: grants
     * ROLE_TUTOR, stores the photo if one came, and creates the profile with
     * its languages (with the certificates that came) and weekly availability. All in a single transaction: the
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
     * @throws ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException
     *         if a certificate came for a language the publication does not offer.
     * @throws ar.edu.itba.paw.model.exceptions.InvalidAdvanceDaysException
     *         if minimum or maximum advance notice days are out of bounds or min > max.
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
     * The profile with that id whether it is published or paused, with its
     * languages, availability and rating: for what keeps working while the
     * publication is paused (editing it, the classes already requested).
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     */
    Tutor getById(long tutorId);

    /**
     * The profile as the viewer may see it: a published one to anyone, a
     * paused one only to its own tutor and to verified admins ({@code viewer} null
     * for a visitor).
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no profile with that id, or it is paused and the
     *         viewer is not its tutor.
     */
    Tutor getVisibleById(long tutorId, User viewer);

    /**
     * Pauses the tutor's publication: students stop finding the profile and
     * cannot send it new class requests. The classes already confirmed or
     * still pending are kept as they are, and the tutor can still answer the
     * pending ones. Idempotent: pausing a paused profile changes nothing.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     */
    void pausePublication(long tutorId);

    /**
     * Publishes a paused profile again, as it was left. Idempotent.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     */
    void resumePublication(long tutorId);

    /**
     * Replaces presentation, modalities, neighborhood, languages+prices,
     * availability, photo and certificates of a tutor profile (published or paused),
     * in a single transaction. A new certificate replaces the stored one of its
     * language, the removed ones and those of the languages no longer offered
     * are deleted, and the others are kept. The photo: if {@code publication} does not carry a new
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
     * @throws ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException
     *         if a certificate came for a language the publication does not offer.
     * @throws ar.edu.itba.paw.model.exceptions.InvalidAdvanceDaysException
     *         if minimum or maximum advance notice days are out of bounds or min > max.
     */
    Tutor updateProfile(long tutorId, TutorPublicationDTO publication);

    /**
     * The tutors teaching the assistant's language, ranked by how many of the
     * other answers (level, modality, schedule, budget) they meet, with their
     * rating. Up to {@link TutorRecommendationCriteriaDTO#getLimit()} of them,
     * even if their affinity is 0: only the language filters.
     */
    List<TutorMatchDTO> recommend(TutorRecommendationCriteriaDTO criteria);

    /**
     * The certificate the tutor uploaded for that language. Visible as the
     * profile is (see {@link #getVisibleById}): the tutor still reaches their
     * own while the publication is paused.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if the profile is not visible to the viewer.
     * @throws ar.edu.itba.paw.model.exceptions.CertificateNotFoundException
     *         if the tutor does not teach that language or has no certificate for it.
     */
    Certificate getCertificate(long tutorId, Language language, User viewer);

    /**
     * Marks the tutor as one of the student's favorites. Idempotent: marking
     * an already favorite tutor changes nothing.
     *
     * @throws ar.edu.itba.paw.model.exceptions.SelfFavoriteException
     *         if the student is the tutor.
     * @throws ar.edu.itba.paw.model.exceptions.FavoriteAlreadyExistsException
     *         if a concurrent request marked it first.
     */
    void addFavorite(User student, long tutorId);

    /** The tutor stops being one of the student's favorites; a no-op if it was not. */
    void removeFavorite(User student, long tutorId);

    /** Whether the student marked the tutor as favorite. */
    boolean isFavorite(User student, Tutor tutor);

    void delete(long tutorId);

    /**
     * The language row with that id.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException
     *         if there is no such row.
     */
    TutorLanguage getLanguageById(long tutorLanguageId);

    /** Certificates waiting for review, with their tutor. */
    PageDTO<PendingCertificateDTO> findPendingCertificates(int page, int pageSize);

    /** How many certificates are waiting for review. */
    int countPendingCertificates();

    /**
     * Admin review: marks the certificate on file for that language as
     * verified. {@code reviewedCertificateId} is the one the admin looked at;
     * who may call it is decided by the security configuration.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException
     *         if the language is gone.
     * @throws ar.edu.itba.paw.model.exceptions.CertificateNotFoundException
     *         if the language has no certificate.
     * @throws ar.edu.itba.paw.model.exceptions.CertificateChangedException
     *         if the certificate on file is not the reviewed one.
     */
    void verifyCertificate(TutorLanguage language, long reviewedCertificateId);

    /**
     * Admin review: removes the certificate on file for that language and
     * tells the tutor by mail. Same preconditions and exceptions as
     * {@link #verifyCertificate}.
     */
    void rejectCertificate(TutorLanguage language, long reviewedCertificateId);

}
