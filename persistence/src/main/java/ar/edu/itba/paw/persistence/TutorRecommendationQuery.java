package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Time;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorRecommendationCriteria;

/**
 * Translates the assistant's answers into the ranked id query: the language
 * filters, every other answer adds one term to the affinity score. Nothing
 * that comes from the request is concatenated into the SQL: values are bound.
 */
final class TutorRecommendationQuery {

    private static final int FULL_AFFINITY = 100;

    /** availability_rules.weekday counts from Monday = 0 (see WeeklyTimeRange). */
    private static final List<Short> WEEKEND_DAYS = Arrays.asList(
            (short) (DayOfWeek.SATURDAY.getValue() - 1),
            (short) (DayOfWeek.SUNDAY.getValue() - 1));

    private static final String TEACHES_LANGUAGE = "SELECT 1 FROM tutor_languages tl"
            + " WHERE tl.tutor_id = p.tutor_id AND tl.language_code = :language";

    private final MapSqlParameterSource params = new MapSqlParameterSource();
    private final List<String> scoreTerms = new ArrayList<>();
    private String excludeTutorClause = "";

    TutorRecommendationQuery(final TutorRecommendationCriteria criteria) {
        params.addValue("language", criteria.getLanguage().getCode());
        params.addValue("limit", criteria.getLimit());
        addCategoryTerm(criteria.getCategories());
        addLevelTerm(criteria.getLevel());
        addModalityTerm(criteria.getModality());
        addScheduleTerm(criteria.getTimeBands(), criteria.isWeekend());
        addPriceTerm(criteria.getMaxHourlyRate());
        addExcludeTutorClause(criteria.getExcludeTutorId());
    }

    /**
     * The ranked page of ids with their affinity. created_at and then the id
     * break ties, so the same answers always recommend the same tutors.
     */
    String sql() {
        return "SELECT p.tutor_id AS tutor_id, " + affinity() + " AS affinity"
                + " FROM tutor_profiles p"
                + " WHERE p.published = TRUE AND EXISTS (" + TEACHES_LANGUAGE + ")" + excludeTutorClause
                + " ORDER BY affinity DESC, p.created_at DESC, p.tutor_id DESC"
                + " LIMIT :limit";
    }

    MapSqlParameterSource params() {
        return params;
    }

    /** Share of the stated preferences the tutor meets; with none stated, every tutor fully matches. */
    private String affinity() {
        if (scoreTerms.isEmpty()) {
            return String.valueOf(FULL_AFFINITY);
        }
        return "CAST((" + String.join(" + ", scoreTerms) + ") * " + FULL_AFFINITY
                + " / " + scoreTerms.size() + " AS INTEGER)";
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
        addTerm("SELECT 1 FROM tutor_categories tc WHERE tc.tutor_id = p.tutor_id AND tc.category IN (:categories)");
        params.addValue("categories", categories.stream().map(TutorCategory::name).collect(Collectors.toList()));
    }

    /** The tutor teaches the language at the student's level. */
    private void addLevelTerm(final ProficiencyLevel level) {
        if (level == null) {
            return;
        }
        // CEFR codes sort lexicographically the same as their actual level.
        addTerm(TEACHES_LANGUAGE + " AND tl.min_level <= :level AND tl.max_level >= :level");
        params.addValue("level", level.name());
    }

    private void addModalityTerm(final Modality modality) {
        if (modality == null) {
            return;
        }
        addTerm("SELECT 1 FROM tutor_modalities tm WHERE tm.tutor_id = p.tutor_id AND tm.modality = :modality");
        params.addValue("modality", modality.name());
    }

    /** The tutor has a current slot overlapping any of the bands, or any slot on a weekend. */
    private void addScheduleTerm(final Set<TimeBand> timeBands, final boolean weekend) {
        if (timeBands.isEmpty() && !weekend) {
            return;
        }
        final List<String> slotClauses = new ArrayList<>();
        int bandIndex = 0;
        for (final TimeBand band : timeBands) {
            final String startParam = "bandStart" + bandIndex;
            final String endParam = "bandEnd" + bandIndex;
            slotClauses.add("(a.time_start < :" + endParam + " AND a.time_end > :" + startParam + ")");
            params.addValue(startParam, Time.valueOf(band.getStart()));
            params.addValue(endParam, Time.valueOf(band.getEnd()));
            bandIndex++;
        }
        if (weekend) {
            slotClauses.add("a.weekday IN (:weekendDays)");
            params.addValue("weekendDays", WEEKEND_DAYS);
        }
        addTerm("SELECT 1 FROM availability_rules a WHERE a.tutor_id = p.tutor_id AND"
                + TutorJdbcDao.CURRENT_AVAILABILITY
                + " AND (" + String.join(" OR ", slotClauses) + ")");
    }

    /** The tutor's rate for the language is within budget. */
    private void addPriceTerm(final BigDecimal maxHourlyRate) {
        if (maxHourlyRate == null) {
            return;
        }
        addTerm(TEACHES_LANGUAGE + " AND tl.hourly_rate <= :maxHourlyRate");
        params.addValue("maxHourlyRate", maxHourlyRate);
    }

    /** Keeps the caller's own tutor profile out of their own recommendations. */
    private void addExcludeTutorClause(final Long excludeTutorId) {
        if (excludeTutorId == null) {
            return;
        }
        excludeTutorClause = " AND p.tutor_id <> :excludeTutorId";
        params.addValue("excludeTutorId", excludeTutorId);
    }
}
