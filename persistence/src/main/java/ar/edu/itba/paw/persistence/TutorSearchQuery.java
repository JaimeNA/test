package ar.edu.itba.paw.persistence;

import java.sql.Time;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.TutorSortField;

/**
 * Translates the search criteria into dynamic SQL: the WHERE clause with its
 * bound parameters, and the ORDER BY. The same object serves the page query
 * and the COUNT, so both filter exactly alike.
 *
 * Nothing that comes from the request is concatenated into the SQL: values are
 * bound and the sort column comes from {@link TutorSortField}.
 */
final class TutorSearchQuery {

    /** The user's input is escaped: a stray % must not become a wildcard. */
    private static final char LIKE_ESCAPE = '!';
    private static final String LIKE_ESCAPE_CLAUSE = " ESCAPE '!'";

    /** The select-list name of the affinity column, which the ORDER BY refers to. */
    private static final String AFFINITY_COLUMN = "affinity";

    private final TutorSearchCriteriaDTO criteria;
    private final Map<String, Object> params = new HashMap<>();
    private final StringBuilder where = new StringBuilder(" WHERE p.published = TRUE");
    /** Only when sorting by it: otherwise the preferences add nothing to the SQL. */
    private final TutorAffinityScore affinity;

    TutorSearchQuery(final TutorSearchCriteriaDTO criteria) {
        this.criteria = criteria;
        this.affinity = criteria.isSortedByAffinity()
                ? new TutorAffinityScore(criteria.getPreferences(), criteria.getLanguage())
                : null;
        appendTextFilter();
        appendLanguageFilters();
        appendProfileFilters();
        appendAvailabilityFilter();
        appendExcludeFilters();
        appendFavoritesFilter();
    }

    String whereClause() {
        return where.toString();
    }

    /** Filter parameters; the page adds its limit/offset (and the affinity's) on top. */
    Map<String, Object> filterParams() {
        return params;
    }

    Map<String, Object> pageParams() {
        final Map<String, Object> page = new HashMap<>(params);
        if (affinity != null) {
            page.putAll(affinity.params());
        }
        page.put("limit", criteria.getPageSize());
        page.put("offset", (long) (criteria.getPage() - 1) * criteria.getPageSize());
        return page;
    }

    /**
     * The affinity column of the page's id query: the score when sorting by it,
     * a null otherwise, so the query always has the same two columns. The id
     * query is grouped by tutor and the score depends only on the tutor, so it
     * is the same on every row of a group: MAX just picks it, as an aggregate,
     * which is what a grouped SELECT list accepts on both Postgres and HSQLDB.
     */
    String affinityColumn() {
        final String score = affinity != null ? "MAX(" + affinity.expression() + ")" : "CAST(NULL AS INTEGER)";
        return score + " AS " + AFFINITY_COLUMN;
    }

    /**
     * ORDER BY of the grouped id query, where the price is still an aggregate.
     * No sort column is unique (profiles created in the same transaction share
     * created_at, two tutors can share a minimum rate, a name or an affinity), so
     * the tutor id closes the order: with LIMIT/OFFSET, ties must come out the
     * same way on every request or a tutor could land on two pages or on none.
     * Equal affinities show the newest profiles first.
     */
    String orderBy() {
        final String tieBreak = criteria.isSortedByAffinity() ? ", p.created_at" + direction() : "";
        return sortColumn() + direction() + tieBreak + ", p.tutor_id" + direction();
    }

    private String sortColumn() {
        switch (criteria.getSortField()) {
            case PRICE: return "MIN(l.hourly_rate)";
            case NAME: return "u.name";
            case AFFINITY: return AFFINITY_COLUMN;
            default: return "p.created_at";
        }
    }

    private String direction() {
        return " " + criteria.getSortDirection().name();
    }

    private void appendTextFilter() {
        if (criteria.getQuery() == null || criteria.getQuery().isEmpty()) {
            return;
        }
        where.append(" AND (LOWER(u.name) LIKE :query").append(LIKE_ESCAPE_CLAUSE)
                .append(" OR LOWER(p.presentation) LIKE :query").append(LIKE_ESCAPE_CLAUSE);
        params.put("query", "%" + escapeLike(criteria.getQuery().toLowerCase()) + "%");

        // The free text also matches a language name (e.g. "aleman"), resolved
        // separately by LanguageNameMatcher against the tutor's languages.
        if (criteria.getQueryLanguage() != null) {
            where.append(" OR l.language_code = :queryLanguage");
            params.put("queryLanguage", criteria.getQueryLanguage().getCode());
        }
        where.append(")");
    }

    private void appendLanguageFilters() {
        if (criteria.getLanguage() != null) {
            where.append(" AND l.language_code = :languageCode");
            params.put("languageCode", criteria.getLanguage().getCode());
        }
        if (criteria.getMinLevel() != null) {
            // CEFR codes sort lexicographically the same as their actual level.
            where.append(" AND l.max_level >= :minLevel");
            params.put("minLevel", criteria.getMinLevel().name());
        }
        appendStudentLanguagesFilter();
        if (criteria.getMaxHourlyRate() != null) {
            where.append(" AND l.hourly_rate <= :maxHourlyRate");
            params.put("maxHourlyRate", criteria.getMaxHourlyRate());
        }
    }

    /**
     * "Tutors for you": matches a tutor teaching any of the student's
     * (language, level) pairs, same rule per pair as {@link #appendLanguageFilters}
     * (max_level >= level). Independent of the single language/level filter above.
     */
    private void appendStudentLanguagesFilter() {
        final List<StudentLanguage> studentLanguages = criteria.getStudentLanguages();
        if (studentLanguages.isEmpty()) {
            return;
        }
        final List<String> pairClauses = new ArrayList<>();
        for (int i = 0; i < studentLanguages.size(); i++) {
            final StudentLanguage studentLanguage = studentLanguages.get(i);
            final String languageParam = "studentLanguage" + i;
            final String levelParam = "studentLevel" + i;
            pairClauses.add("(l.language_code = :" + languageParam + " AND l.max_level >= :" + levelParam + ")");
            params.put(languageParam, studentLanguage.getLanguage().getCode());
            params.put(levelParam, studentLanguage.getLevel().name());
        }
        where.append(" AND (").append(String.join(" OR ", pairClauses)).append(")");
    }

    private void appendProfileFilters() {
        if (criteria.getNeighborhoodId() != null) {
            where.append(" AND p.neighborhood_id = :neighborhoodId");
            params.put("neighborhoodId", criteria.getNeighborhoodId());
        }
        if (!criteria.getModalities().isEmpty()) {
            // EXISTS, not a join: a tutor can offer both modalities and the
            // join would duplicate rows against the languages one.
            where.append(" AND EXISTS (SELECT 1 FROM tutor_modalities tm"
                    + " WHERE tm.tutor_id = p.tutor_id AND tm.modality IN (:modalities))");
            params.put("modalities", criteria.getModalities().stream()
                    .map(Modality::name).collect(Collectors.toList()));
        }
        if (!criteria.getCategories().isEmpty()) {
            // EXISTS, not a join, for the same reason as the modalities: a tutor
            // can match several chosen categories and must be listed (and
            // counted) once.
            where.append(" AND EXISTS (SELECT 1 FROM tutor_categories tc"
                    + " WHERE tc.tutor_id = p.tutor_id AND tc.category IN (:categories))");
            params.put("categories", criteria.getCategories().stream()
                    .map(TutorCategory::name).collect(Collectors.toList()));
        }
    }

    private void appendAvailabilityFilter() {
        if (criteria.getWeekday() == null && criteria.getTimeBand() == null) {
            return;
        }

        where.append(" AND EXISTS (SELECT 1 FROM availability_rules a WHERE a.tutor_id = p.tutor_id AND")
                .append(TutorJpaDao.CURRENT_AVAILABILITY);
        if (criteria.getWeekday() != null) {
            where.append(" AND a.weekday = :weekday");
            params.put("weekday", criteria.getWeekday());
        }
        if (criteria.getTimeBand() != null) {
            final TimeBand band = criteria.getTimeBand();
            where.append(" AND a.time_start < :bandEnd AND a.time_end > :bandStart");
            params.put("bandStart", Time.valueOf(band.getStart()));
            params.put("bandEnd", Time.valueOf(band.getEnd()));
        }
        where.append(")");
    }

    /**
     * The user asked to be left out, and "tutors for you" never suggests the
     * student's own tutor profile.
     */
    private void appendExcludeFilters() {
        if (criteria.getExcludeUserId() != null) {
            where.append(" AND p.tutor_id <> :excludeUserId");
            params.put("excludeUserId", criteria.getExcludeUserId());
        }
        if (criteria.getSuggestedForUserId() != null) {
            where.append(" AND p.tutor_id <> :suggestedForUserId");
            params.put("suggestedForUserId", criteria.getSuggestedForUserId());
        }
    }

    /** EXISTS, not a join: a favorite pair is unique, but a join would still add a table to the grouped id query. */
    private void appendFavoritesFilter() {
        if (criteria.getFavoritedByUserId() == null) {
            return;
        }
        where.append(" AND EXISTS (SELECT 1 FROM favorite_tutors f"
                + " WHERE f.tutor_id = p.tutor_id AND f.student_id = :favoritedByUserId)");
        params.put("favoritedByUserId", criteria.getFavoritedByUserId());
    }

    private static String escapeLike(final String value) {
        final StringBuilder escaped = new StringBuilder();
        for (final char c : value.toCharArray()) {
            if (c == '%' || c == '_' || c == LIKE_ESCAPE) {
                escaped.append(LIKE_ESCAPE);
            }
            escaped.append(c);
        }
        return escaped.toString();
    }
}
