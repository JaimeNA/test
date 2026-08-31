package ar.edu.itba.paw.model;

import java.math.BigDecimal;

/**
 * Filtros combinables de la busqueda de tutores. Todos son opcionales: los
 * que vienen en null no agregan clausula al SQL. La capa web arma uno a
 * partir del form; el DAO lo traduce a SQL dinamico.
 */
public class TutorSearchCriteria {

    private final String query;
    private final Language language;
    private final ProficiencyLevel minLevel;
    private final Modality modality;
    private final BigDecimal maxHourlyRate;
    private final Short weekday;
    private final TimeBand timeBand;
    private final TutorSortField sortField;
    private final SortDirection sortDirection;
    private final int page;
    private final int pageSize;

    private TutorSearchCriteria(Builder b) {
        this.query = b.query;
        this.language = b.language;
        this.minLevel = b.minLevel;
        this.modality = b.modality;
        this.maxHourlyRate = b.maxHourlyRate;
        this.weekday = b.weekday;
        this.timeBand = b.timeBand;
        this.sortField = b.sortField;
        this.sortDirection = b.sortDirection;
        this.page = b.page;
        this.pageSize = b.pageSize;
    }

    public String getQuery() { return query; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public Modality getModality() { return modality; }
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
        private Language language;
        private ProficiencyLevel minLevel;
        private Modality modality;
        private BigDecimal maxHourlyRate;
        private Short weekday;
        private TimeBand timeBand;
        private TutorSortField sortField = TutorSortField.NEWEST;
        private SortDirection sortDirection = SortDirection.DESC;
        private int page = 1;
        private int pageSize = Page.DEFAULT_PAGE_SIZE;

        private Builder() { }

        public Builder query(String query) { this.query = query; return this; }
        public Builder language(Language language) { this.language = language; return this; }
        public Builder minLevel(ProficiencyLevel minLevel) { this.minLevel = minLevel; return this; }
        public Builder modality(Modality modality) { this.modality = modality; return this; }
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
