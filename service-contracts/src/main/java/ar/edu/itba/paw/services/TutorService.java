package ar.edu.itba.paw.services;


import java.util.List;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.PendingCertificateDTO;
import ar.edu.itba.paw.model.dto.SavedDTO;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

public interface TutorService {

    /**
     * Creates or replaces the tutor profile of the user with that id (a
     * profile's id is its user's id), in a single transaction.
     * <p>
     * Without a profile, it creates one as a draft (not published), with its
     * languages, certificates and weekly availability, and grants the user
     * ROLE_TUTOR. With one, published or paused, it replaces presentation,
     * modalities, neighborhood, languages and prices, availability, photo and
     * certificates, and keeps whether it is published. A new certificate
     * replaces the stored one of its language, the removed ones and those of the
     * languages no longer offered are deleted, and the others are kept. A
     * photo, if one came, becomes the account's; without one the account keeps
     * its own.
     * </p>
     * <p>
     * Ownership (that the principal is that user) is not checked here: the
     * security configuration already guarantees it.
     * </p>
     *
     * @return the profile, and whether it was created.
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException
     *         if there is no user with that id.
     * @throws ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException
     *         if the tutor is in-person and the chosen neighborhood is not in the catalog.
     * @throws ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException
     *         if the same language appears more than once.
     * @throws ar.edu.itba.paw.model.exceptions.TooManyCategoriesException
     *         if it chooses more categories than {@code TutorCategory.MAX_PER_TUTOR}.
     * @throws ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException
     *         if a certificate came for a language it does not offer.
     * @throws ar.edu.itba.paw.model.exceptions.InvalidAdvanceDaysException
     *         if minimum or maximum advance notice days are out of bounds or min > max.
     */
    SavedDTO<Tutor> save(long tutorId, TutorPublicationDTO publication);

    /**
     * Page of published tutors matching the criteria, with their rating.
     * Filtering, ordering and pagination are resolved in SQL. Free text naming
     * a language also finds the tutors teaching it. Suggested for a student,
     * only the tutors teaching what they learn, at their level (any tutor if
     * they learn nothing yet), never themself. Sorted by affinity, each tutor
     * carries the share of the preferences they meet; otherwise it is null.
     */
    PageDTO<TutorMatchDTO> search(TutorSearchCriteriaDTO criteria);

    /**
     * The published profile with that id, with its user and languages.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *                                                                 if there is
     *                                                                 no published
     *                                                                 tutor with
     *                                                                 that id.
     */
    Tutor getPublishedById(long tutorId);

    /**
     * Same as {@link #getPublishedById}, but the tutor stays locked until the caller's transaction ends, so
     * concurrent bookings for the same tutor are serialized: the availability and overlap checks a booking runs
     * on the returned tutor, and its insert, cannot interleave with another booking. The lock is released when
     * the transaction that took it ends, which is why there must already be one: called outside a transaction it
     * fails instead of silently locking nothing.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException if there is no published tutor with that
     *                                                                 id.
     */
    Tutor getPublishedByIdForBooking(long tutorId);

    /**
     * The profile with that id whether it is published or paused, with its
     * languages: for what keeps working while the publication is paused
     * (editing it, the classes already requested).
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     */
    Tutor getById(long tutorId);

    /** The tutor's active weekly availability slots as of today, ordered by weekday and start time. */
    List<WeeklyTimeRange> getCurrentAvailability(long tutorId);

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
     * Stores a certificate for a language the tutor offers, in place of the one it had, which is
     * deleted. The new one is unverified until an admin reviews it.
     *
     * @return the certificate stored, with its id.
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no profile with that id.
     * @throws ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException
     *         if the tutor does not offer that language.
     */
    Certificate uploadCertificate(long tutorId, Language language, FileContentDTO content);

    /**
     * A certificate a tutor uploaded. Visible as the profile is (see {@link #getVisibleById}):
     * the tutor still reaches their own while the publication is paused.
     *
     * @throws ar.edu.itba.paw.model.exceptions.CertificateNotFoundException
     *         if no offered language holds it.
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if the profile is not visible to the viewer.
     */
    Certificate getCertificate(long certificateId, User viewer);

    /**
     * The offered language a certificate backs, which says whose it is.
     *
     * @throws ar.edu.itba.paw.model.exceptions.CertificateNotFoundException
     *         if no offered language holds it.
     */
    TutorLanguage getCertifiedLanguage(long certificateId);

    /**
     * Removes a certificate: its language stays offered, without one. When someone other than
     * the tutor removes it (an admin rejecting it), the tutor is told by mail.
     *
     * @throws ar.edu.itba.paw.model.exceptions.CertificateNotFoundException
     *         if no offered language holds it.
     * @throws ar.edu.itba.paw.model.exceptions.CertificateChangedException
     *         if the tutor replaced it while it was being removed.
     */
    void deleteCertificate(long certificateId, User actor);

    /**
     * Marks the tutor as one of the student's favorites. Idempotent: marking
     * an already favorite tutor changes nothing.
     *
     * @return whether it was marked now (false if it already was a favorite).
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     * @throws ar.edu.itba.paw.model.exceptions.SelfFavoriteException
     *         if the student is the tutor.
     * @throws ar.edu.itba.paw.model.exceptions.FavoriteAlreadyExistsException
     *         if a concurrent request marked it first.
     */
    boolean addFavorite(User student, long tutorId);

    /** The tutor stops being one of the student's favorites; a no-op if it was not. */
    void removeFavorite(User student, long tutorId);

    /**
     * The tutor, as one of the student's favorites.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     * @throws ar.edu.itba.paw.model.exceptions.FavoriteNotFoundException
     *         if the student did not mark it as favorite.
     */
    Tutor getFavorite(User student, long tutorId);

    /**
     * Admin removal of a tutor profile, in one transaction: its classes still to come, single and
     * weekly, are cancelled (each student gets their mail and notification) and the past ones deleted,
     * the profile goes with its languages, reviews and favorites, and the user stops being a tutor.
     * The account itself stays. Who may call it is decided by the security configuration.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         if there is no tutor profile with that id.
     */
    void delete(long tutorId);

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
    void verifyCertificate(long tutorLanguageId, long reviewedCertificateId);

    /**
     * Admin review: removes the certificate on file for that language and
     * tells the tutor by mail. Same preconditions and exceptions as
     * {@link #verifyCertificate}.
     */
    void rejectCertificate(long tutorLanguageId, long reviewedCertificateId);

}
