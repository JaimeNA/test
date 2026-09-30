package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * Owner of the tables of the tutor aggregate: {@code tutor_profiles},
 * {@code tutor_modalities}, {@code tutor_languages}, {@code tutor_categories}
 * and {@code availability_rules}. It reads them joining {@code users}, which
 * belongs to {@code UserDao}, to avoid one query per listed tutor.
 */
public interface TutorDao {

    /**
     * Creates the profile of the given user and returns it as the row was
     * left, still without its collections (languages, categories and
     * availability are inserted separately). The id is the user's: {@code
     * tutor_profiles} shares its PK with {@code users}.
     */
    Tutor createProfile(User user, String headline, String presentation, boolean published,
            short minutesPerClass, Set<Modality> modalities, Neighborhood neighborhood);

    /** Inserts all of the tutor's languages in a single batch statement. */
    void createLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /** Inserts all of the tutor's categories in a single batch statement; an empty set inserts nothing. */
    void createCategories(long tutorId, Set<TutorCategory> categories);

    /** Inserts all the availability slots in a single batch statement. */
    void createAvailability(long tutorId, List<WeeklyTimeRange> ranges);

    /**
     * Replaces presentation, modalities and neighborhood of an already
     * published profile. Modalities are replaced atomically (DELETE + INSERT
     * batch of {@code tutor_modalities}): nothing references them from
     * outside, so deleting them is safe.
     */
    void updateProfile(long tutorId, String headline, String presentation, Set<Modality> modalities,
            Neighborhood neighborhood);

    /**
     * Atomic replacement (DELETE + INSERT batch) of the offered languages.
     * Same as {@link #createLanguages}, but over a profile that already had
     * languages: nothing references {@code tutor_languages} from outside, so
     * deleting them is safe.
     */
    void updateLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /**
     * Atomic replacement (DELETE + INSERT batch) of the tutor's categories; an
     * empty set leaves the tutor with none. Nothing references
     * {@code tutor_categories} from outside, so deleting them is safe.
     */
    void updateCategories(long tutorId, Set<TutorCategory> categories);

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
    List<Tutor> search(TutorSearchCriteria criteria);

    /** How many tutors match the criteria, ignoring page and order. */
    int count(TutorSearchCriteria criteria);

    /** The published profile with that id, with its user, languages, categories and availability. */
    Optional<Tutor> findPublishedById(long tutorId);

    /**
     * Returns the top {@code limit} published tutors ranked by affinity with
     * the given wizard criteria. The affinity is a score computed in SQL based
     * on how many criteria each tutor satisfies. The result is a map from
     * tutor id to affinity percentage (0–100). Every published tutor is
     * eligible, even if it matches none of the criteria (affinity 0).
     */
    Map<Long, Integer> recommend(Language language, ProficiencyLevel level,
            Set<Modality> modalities, Set<TimeBand> timeBands, boolean weekend,
            BigDecimal maxHourlyRate, int limit);
}
