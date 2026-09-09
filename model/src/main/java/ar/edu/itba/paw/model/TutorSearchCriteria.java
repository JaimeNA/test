package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

/**
 * Filtros combinables de la busqueda de tutores. Todos son opcionales: los
 * que vienen en null (o vacios, para las colecciones) no agregan clausula al
 * SQL. La capa web arma uno a partir del form; el DAO lo traduce a SQL
 * dinamico.
 */
public class TutorSearchCriteria {

    private final String query;
    private final Language queryLanguage;
    private final Language language;
    private final ProficiencyLevel minLevel;
    private final Set<Modality> modalities;
    private final Long neighborhoodId;
    private final BigDecimal maxHourlyRate;
    private final Short weekday;
    private final TimeBand timeBand;
    private final TutorSortField sortField;
    private final SortDirection sortDirection;
    private final int page;
    private final int pageSize;

    private TutorSearchCriteria(Builder b) {
        this.query = b.query;
        this.queryLanguage = b.queryLanguage;
        this.language = b.language;
        this.minLevel = b.minLevel;
        this.modalities = Collections.unmodifiableSet(b.modalities);
        this.neighborhoodId = b.neighborhoodId;
        this.maxHourlyRate = b.maxHourlyRate;
        this.weekday = b.weekday;
        this.timeBand = b.timeBand;
        this.sortField = b.sortField;
        this.sortDirection = b.sortDirection;
        this.page = b.page;
        this.pageSize = b.pageSize;
    }

    public String getQuery() { return query; }
    /** Idioma que matcheo el texto libre de {@link #getQuery()} (p.ej. "aleman"), si matcheo alguno. */
    public Language getQueryLanguage() { return queryLanguage; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public Set<Modality> getModalities() { return modalities; }
    /** Id del barrio elegido, o null si no se filtra por barrio. */
    public Long getNeighborhoodId() { return neighborhoodId; }
    public BigDecimal getMaxHourlyRate() { return maxHourlyRate; }
    public Short getWeekday() { return weekday; }
    public TimeBand getTimeBand() { return timeBand; }
    public TutorSortField getSortField() { return sortField; }
    public SortDirection getSortDirection() { return sortDirection; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String query;
        private Language queryLanguage;
        private Language language;
        private ProficiencyLevel minLevel;
        private Set<Modality> modalities = Collections.emptySet();
        private Long neighborhoodId;
        private BigDecimal maxHourlyRate;
        private Short weekday;
        private TimeBand timeBand;
        private TutorSortField sortField = TutorSortField.NEWEST;
        private SortDirection sortDirection = SortDirection.DESC;
        private int page = 1;
        private int pageSize = Page.DEFAULT_PAGE_SIZE;

        private Builder() { }

        public Builder query(String query) { this.query = query; return this; }
        public Builder queryLanguage(Language queryLanguage) { this.queryLanguage = queryLanguage; return this; }
        public Builder language(Language language) { this.language = language; return this; }
        public Builder minLevel(ProficiencyLevel minLevel) { this.minLevel = minLevel; return this; }
        public Builder modalities(Set<Modality> modalities) { this.modalities = modalities; return this; }
        public Builder neighborhoodId(Long neighborhoodId) { this.neighborhoodId = neighborhoodId; return this; }
        public Builder maxHourlyRate(BigDecimal maxHourlyRate) { this.maxHourlyRate = maxHourlyRate; return this; }
        public Builder weekday(Short weekday) { this.weekday = weekday; return this; }
        public Builder timeBand(TimeBand timeBand) { this.timeBand = timeBand; return this; }
        public Builder sortField(TutorSortField sortField) { this.sortField = sortField; return this; }
        public Builder sortDirection(SortDirection sortDirection) { this.sortDirection = sortDirection; return this; }
        public Builder page(int page) { this.page = page; return this; }
        public Builder pageSize(int pageSize) { this.pageSize = pageSize; return this; }

        public TutorSearchCriteria build() { return new TutorSearchCriteria(this); }
    }
}
