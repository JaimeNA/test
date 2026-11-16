package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.PendingCertificateDTO;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorRecommendationCriteriaDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * Owner of the tables of the tutor aggregate: {@code tutor_profiles},
 * {@code tutor_modalities}, {@code tutor_languages},
 * {@code tutor_categories}, {@code availability_rules} and
 * {@code favorite_tutors} (its search filters on it). It reads them
 * joining {@code users}, which belongs to {@code UserDao}, to avoid one query
 * per listed tutor.
 */
public interface TutorDao {

    /**
     * Creates the profile of the given user and returns it as the row was
     * left, still without its collections (languages, categories and
     * availability are inserted separately). The id is the user's: {@code
     * tutor_profiles} shares its PK with {@code users}.
     */
    Tutor createProfile(User user, String headline, String presentation, boolean published,
            short minutesPerClass, Set<Modality> modalities, Neighborhood neighborhood,
            int minAdvanceDays, int maxAdvanceDays);

    /** Stores the languages the tutor offers, all at the same rate. */
    void createLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /** Stores the tutor's categories; an empty set stores nothing. */
    void createCategories(long tutorId, Set<TutorCategory> categories);

    /** Stores the weekly availability slots, valid from today. */
    void createAvailability(long tutorId, List<WeeklyTimeRange> ranges);

    /**
     * Replaces presentation, modalities and neighborhood of an already
     * published profile. The previous modalities are deleted: nothing
     * references {@code tutor_modalities} from outside, so that is safe.
     */
    void updateProfile(long tutorId, String headline, String presentation, Set<Modality> modalities,
            Neighborhood neighborhood, int minAdvanceDays, int maxAdvanceDays);

    /**
     * Replaces the offered languages. Same as {@link #createLanguages}, but
     * over a profile that already had languages: the ones it no longer offers
     * are deleted (nothing references {@code tutor_languages} from outside, so
     * that is safe) and the ones it keeps are updated in place.
     */
    void updateLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /**
     * Replaces the tutor's categories; an empty set leaves the tutor with
     * none. Nothing references {@code tutor_categories} from outside, so
     * deleting them is safe.
     */
    void updateCategories(long tutorId, Set<TutorCategory> categories);

    /**
     * The language now has this certificate, unverified. Only the reference
     * is stored here: the certificate itself belongs to {@code CertificateDao}.
     */
    void replaceCertificate(TutorLanguage language, Certificate certificate);

    /** The language stays offered, without a certificate. */
    void removeCertificate(TutorLanguage language);

    /** The certificate on file backs the language's stated levels. */
    void verifyCertificate(TutorLanguage language);

    /** The offered language with that id, or empty if there is none. */
    Optional<TutorLanguage> findLanguageById(long tutorLanguageId);

    /** Same as {@link #findLanguageById}, locking the row until the end of the transaction. */
    Optional<TutorLanguage> findLanguageByIdForUpdate(long tutorLanguageId);

    /**
     * Page of the certificates not yet verified, oldest first, whether their
     * tutor is published or paused. Each item comes with its tutor, with user
     * and languages.
     */
    PageDTO<PendingCertificateDTO> findPendingCertificates(int page, int pageSize);

    /** How many certificates {@link #findPendingCertificates} lists in total. */
    int countPendingCertificates();

    /**
     * Replaces the current weekly availability with the given slots. Unlike
     * the other replacements, this does not delete the previous rows:
     * {@code reservations.availability_id} references them with
     * {@code ON DELETE RESTRICT}, so a DELETE would fail as soon as a
     * reservation existed over the old agenda. Instead it expires them
     * ({@code valid_until}) and inserts the new ones from today.
     */
    void updateAvailability(long tutorId, List<WeeklyTimeRange> ranges);

    /**
     * Page of published tutors matching the criteria, ordered and bounded in
     * SQL. Each tutor comes with its user, all its languages and its
     * categories; the availability does not (the listing does not show it).
     */
    PageDTO<Tutor> search(TutorSearchCriteriaDTO criteria);

    /** How many tutors match the criteria, ignoring page and order. */
    int count(TutorSearchCriteriaDTO criteria);

    /** The published profile with that id, with its user, languages, categories and availability. */
    Optional<Tutor> findPublishedById(long tutorId);

    /**
     * The profile with that id whether it is published or paused, loaded like
     * {@link #findPublishedById}.
     */
    Optional<Tutor> findById(long tutorId);

    /** Pauses ({@code false}) or resumes ({@code true}) the tutor's publication. */
    void updatePublished(Tutor tutor, boolean published);

    /**
     * The published tutors teaching the criteria's language, best affinity
     * first and at most {@link TutorRecommendationCriteriaDTO#getLimit()} of them.
     * The affinity (0–100) is the share of the other preferences each tutor
     * meets, computed in SQL; a tutor meeting none is still eligible. Each
     * tutor comes with its user, all its languages and its categories, as in
     * {@link #search}.
     */
    List<TutorMatchDTO> recommend(TutorRecommendationCriteriaDTO criteria);

    /** Stores the favorite; idempotent: the pair already stored is left as it is. */
    void addFavorite(User student, Tutor tutor);

    /** Deletes the favorite; a pair that was not stored changes nothing. */
    void removeFavorite(User student, Tutor tutor);

    boolean delete(final long tutorId);

    boolean isFavorite(User student, Tutor tutor);
}
