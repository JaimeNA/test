package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Time;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.dto.TutorPreferencesDTO;

/**
 * The affinity of a tutor ({@code p}) to the student's preferences, as a SQL
 * expression: each preference met adds one term, and the score is the share of
 * terms met as a percentage (100 with no preferences). Used by
 * {@link TutorSearchQuery} to sort by it. Nothing that comes from the request is
 * concatenated into the SQL: values are bound, under names of their own so they
 * cannot clash with the filters'.
 */
final class TutorAffinityScore {

    private static final int FULL_AFFINITY = 100;

    /** availability_rules.weekday counts from Monday = 0 (see WeeklyTimeRange). */
    private static final List<Short> WEEKEND_DAYS = Arrays.asList(
            (short) (DayOfWeek.SATURDAY.getValue() - 1),
            (short) (DayOfWeek.SUNDAY.getValue() - 1));

    private final Map<String, Object> params = new HashMap<>();
    private final List<String> scoreTerms = new ArrayList<>();
    /** The language the level and price preferences are about; null means any. */
    private final Language language;

    /**
     * @param language the language the search filters by, if any: the level and
     *                 price preferences are about that language then, and about
     *                 any language the tutor teaches otherwise.
     */
    TutorAffinityScore(final TutorPreferencesDTO preferences, final Language language) {
        this.language = language;
        addCategoryTerm(preferences.getCategories());
        addLevelTerm(preferences.getLevel());
        addModalityTerm(preferences.getModality());
        addScheduleTerm(preferences.getTimeBands(), preferences.isWeekend());
        addPriceTerm(preferences.getMaxHourlyRate());
    }

    String expression() {
        if (scoreTerms.isEmpty()) {
            return String.valueOf(FULL_AFFINITY);
        }
        return "CAST((" + String.join(" + ", scoreTerms) + ") * " + FULL_AFFINITY
                + " / " + scoreTerms.size() + " AS INTEGER)";
    }

    Map<String, Object> params() {
        return params;
    }

    /** The tutor's language rows a level or price preference is checked against. */
    private String teachesLanguage() {
        final String rows = "SELECT 1 FROM tutor_languages tl WHERE tl.tutor_id = p.tutor_id";
        if (language == null) {
            return rows;
        }
        params.put("prefLanguage", language.getCode());
        return rows + " AND tl.language_code = :prefLanguage";
    }

    private void addTerm(final String subquery) {
        scoreTerms.add("CASE WHEN EXISTS (" + subquery + ") THEN 1 ELSE 0 END");
    }

    /**
     * The tutor specializes in any of the chosen categories: one term however
     * many they pick, the same "any of" rule the listing filters by.
     */
    private void addCategoryTerm(final Set<TutorCategory> categories) {
        if (categories.isEmpty()) {
            return;
        }
        addTerm("SELECT 1 FROM tutor_categories tc WHERE tc.tutor_id = p.tutor_id AND tc.category IN (:prefCategories)");
        params.put("prefCategories", categories.stream().map(TutorCategory::name).collect(Collectors.toList()));
    }

    /** The tutor teaches at the student's level. */
    private void addLevelTerm(final ProficiencyLevel level) {
        if (level == null) {
            return;
        }
        // CEFR codes sort lexicographically the same as their actual level.
        addTerm(teachesLanguage() + " AND tl.min_level <= :prefLevel AND tl.max_level >= :prefLevel");
        params.put("prefLevel", level.name());
    }

    private void addModalityTerm(final Modality modality) {
        if (modality == null) {
            return;
        }
        addTerm("SELECT 1 FROM tutor_modalities tm WHERE tm.tutor_id = p.tutor_id AND tm.modality = :prefModality");
        params.put("prefModality", modality.name());
    }

    /** The tutor has a current slot overlapping any of the bands, or any slot on a weekend. */
    private void addScheduleTerm(final Set<TimeBand> timeBands, final boolean weekend) {
        if (timeBands.isEmpty() && !weekend) {
            return;
        }
        final List<String> slotClauses = new ArrayList<>();
        int bandIndex = 0;
        for (final TimeBand band : timeBands) {
            final String startParam = "prefBandStart" + bandIndex;
            final String endParam = "prefBandEnd" + bandIndex;
            slotClauses.add("(a.time_start < :" + endParam + " AND a.time_end > :" + startParam + ")");
            params.put(startParam, Time.valueOf(band.getStart()));
            params.put(endParam, Time.valueOf(band.getEnd()));
            bandIndex++;
        }
        if (weekend) {
            slotClauses.add("a.weekday IN (:prefWeekendDays)");
            params.put("prefWeekendDays", WEEKEND_DAYS);
        }
        addTerm("SELECT 1 FROM availability_rules a WHERE a.tutor_id = p.tutor_id AND"
                + TutorJpaDao.CURRENT_AVAILABILITY
                + " AND (" + String.join(" OR ", slotClauses) + ")");
    }

    /** The tutor's rate is within budget. */
    private void addPriceTerm(final BigDecimal maxHourlyRate) {
        if (maxHourlyRate == null) {
            return;
        }
        addTerm(teachesLanguage() + " AND tl.hourly_rate <= :prefMaxHourlyRate");
        params.put("prefMaxHourlyRate", maxHourlyRate);
    }
}
