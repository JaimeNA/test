package ar.edu.itba.paw.persistence;

import java.sql.Time;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.TutorSortField;

/**
 * Traduce los criterios de busqueda a SQL dinamico: la clausula WHERE con sus
 * parametros bindeados y el ORDER BY. Un mismo objeto lo usan la consulta de la
 * pagina y la del COUNT, asi que las dos filtran exactamente igual.
 *
 * Nada de lo que viene del request se concatena al SQL: los valores van
 * bindeados y la columna de orden sale de {@link TutorSortField}.
 */
final class TutorSearchQuery {

    private static final String SORT_RATE = "pg.sort_rate";
    private static final String SORT_NAME = "pg.sort_name";
    private static final String SORT_CREATED = "pg.sort_created";

    /** El input del usuario se escapa: un % suelto no puede volverse comodin. */
    private static final char LIKE_ESCAPE = '!';
    private static final String LIKE_ESCAPE_CLAUSE = " ESCAPE '!'";

    private final TutorSearchCriteria criteria;
    private final MapSqlParameterSource params = new MapSqlParameterSource();
    private final StringBuilder where = new StringBuilder(" WHERE p.published = TRUE");

    TutorSearchQuery(final TutorSearchCriteria criteria) {
        this.criteria = criteria;
        appendTextFilter();
        appendLanguageFilters();
        appendProfileFilters();
        appendAvailabilityFilter();
    }

    String whereClause() {
        return where.toString();
    }

    /** Parametros de los filtros; la pagina agrega ademas su limit/offset. */
    MapSqlParameterSource filterParams() {
        return params;
    }

    MapSqlParameterSource pageParams() {
        return new MapSqlParameterSource(params.getValues())
                .addValue("limit", criteria.getPageSize())
                .addValue("offset", (long) (criteria.getPage() - 1) * criteria.getPageSize());
    }

    /** Orden de la subconsulta agrupada, donde el precio todavia es un agregado. */
    String groupedOrderBy() {
        return sortColumn()
                .replace(SORT_RATE, "MIN(l.hourly_rate)")
                .replace(SORT_NAME, "u.name")
                .replace(SORT_CREATED, "p.created_at")
                + direction();
    }

    /** Orden de la consulta externa, que ya lee las columnas de la pagina. */
    String pagedOrderBy() {
        return sortColumn() + direction();
    }

    private String sortColumn() {
        switch (criteria.getSortField()) {
            case PRICE: return SORT_RATE;
            case NAME: return SORT_NAME;
            default: return SORT_CREATED;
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
        params.addValue("query", "%" + escapeLike(criteria.getQuery().toLowerCase()) + "%");

        // El texto libre tambien matchea el nombre de un idioma (p.ej "aleman"),
        // resuelto aparte por LanguageNameMatcher contra los idiomas del tutor.
        if (criteria.getQueryLanguage() != null) {
            where.append(" OR l.language_code = :queryLanguage");
            params.addValue("queryLanguage", criteria.getQueryLanguage().getCode());
        }
        where.append(")");
    }

    private void appendLanguageFilters() {
        if (criteria.getLanguage() != null) {
            where.append(" AND l.language_code = :languageCode");
            params.addValue("languageCode", criteria.getLanguage().getCode());
        }
        if (criteria.getMinLevel() != null) {
            // Los codigos CEFR ordenan lexicograficamente igual que su nivel real.
            where.append(" AND l.max_level >= :minLevel");
            params.addValue("minLevel", criteria.getMinLevel().name());
        }
        if (criteria.getMaxHourlyRate() != null) {
            where.append(" AND l.hourly_rate <= :maxHourlyRate");
            params.addValue("maxHourlyRate", criteria.getMaxHourlyRate());
        }
    }

    private void appendProfileFilters() {
        if (criteria.getNeighborhoodId() != null) {
            where.append(" AND p.neighborhood_id = :neighborhoodId");
            params.addValue("neighborhoodId", criteria.getNeighborhoodId());
        }
        if (!criteria.getModalities().isEmpty()) {
            // EXISTS, no join: un tutor puede ofrecer las dos modalidades y el
            // join duplicaria filas contra el de idiomas.
            where.append(" AND EXISTS (SELECT 1 FROM tutor_modalities tm"
                    + " WHERE tm.tutor_id = p.tutor_id AND tm.modality IN (:modalities))");
            params.addValue("modalities", criteria.getModalities().stream()
                    .map(Modality::name).collect(Collectors.toList()));
        }
    }

    private void appendAvailabilityFilter() {
        if (criteria.getWeekday() == null && criteria.getTimeBand() == null) {
            return;
        }

        where.append(" AND EXISTS (SELECT 1 FROM availability_rules a WHERE a.tutor_id = p.tutor_id AND")
                .append(TutorJdbcDao.CURRENT_AVAILABILITY);
        if (criteria.getWeekday() != null) {
            where.append(" AND a.weekday = :weekday");
            params.addValue("weekday", criteria.getWeekday());
        }
        if (criteria.getTimeBand() != null) {
            final TimeBand band = criteria.getTimeBand();
            where.append(" AND a.time_start < :bandEnd AND a.time_end > :bandStart");
            params.addValue("bandStart", Time.valueOf(band.getStart()));
            params.addValue("bandEnd", Time.valueOf(band.getEnd()));
        }
        where.append(")");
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
