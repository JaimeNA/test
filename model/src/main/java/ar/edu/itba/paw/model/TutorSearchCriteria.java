package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Combinable filters of the tutor search. All are optional: the ones left
 * null (or empty, for collections) add no clause to the SQL. The web layer
 * builds one from the form, the service completes the language the free text
 * names, and the DAO turns it into dynamic SQL.
 */
public class TutorSearchCriteria {

    private final String query;
    private final Language queryLanguage;
    private final Language language;
    private final ProficiencyLevel minLevel;
    private final Set<Modality> modalities;
    private final Set<TutorCategory> categories;
    /**
     * (language, level) pairs a student is learning ("tutors for you"): matches a
     * tutor teaching any of them, same rule as {@link #minLevel} per pair. Ignored
     * when empty; independent of {@link #language}/{@link #minLevel}.
     */
    private final List<StudentLanguage> studentLanguages;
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
        this.categories = Collections.unmodifiableSet(b.categories);
        this.studentLanguages = Collections.unmodifiableList(b.studentLanguages);
        this.neighborhoodId = b.neighborhoodId;
        this.maxHourlyRate = b.maxHourlyRate;
        this.weekday = b.weekday;
        this.timeBand = b.timeBand;
        this.sortField = b.sortField;
        this.sortDirection = b.sortDirection;
        this.page = b.page;
        this.pageSize = b.pageSize;
    }

    private TutorSearchCriteria(final TutorSearchCriteria base, final Language queryLanguage) {
        this.query = base.query;
        this.queryLanguage = queryLanguage;
        this.language = base.language;
        this.minLevel = base.minLevel;
        this.modalities = base.modalities;
        this.categories = base.categories;
        this.studentLanguages = base.studentLanguages;
        this.neighborhoodId = base.neighborhoodId;
        this.maxHourlyRate = base.maxHourlyRate;
        this.weekday = base.weekday;
        this.timeBand = base.timeBand;
        this.sortField = base.sortField;
        this.sortDirection = base.sortDirection;
        this.page = base.page;
        this.pageSize = base.pageSize;
    }

    /** Same criteria, with the language the free text named (resolved by the service). */
    public TutorSearchCriteria withQueryLanguage(final Language queryLanguage) {
        return new TutorSearchCriteria(this, queryLanguage);
    }

    public String getQuery() { return query; }
    /** Language the free text of {@link #getQuery()} names (e.g. "aleman"), if it names one. */
    public Language getQueryLanguage() { return queryLanguage; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public Set<Modality> getModalities() { return modalities; }
    /** Tutors having any of these categories; empty means no category filter. */
    public Set<TutorCategory> getCategories() { return categories; }
    public List<StudentLanguage> getStudentLanguages() { return studentLanguages; }
    /** Id of the chosen neighborhood, or null when not filtering by neighborhood. */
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
        private Set<TutorCategory> categories = Collections.emptySet();
        private List<StudentLanguage> studentLanguages = Collections.emptyList();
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
        public Builder studentLanguages(List<StudentLanguage> studentLanguages) { this.studentLanguages = studentLanguages; return this; }
        public Builder neighborhoodId(Long neighborhoodId) { this.neighborhoodId = neighborhoodId; return this; }
        public Builder categories(Set<TutorCategory> categories) { this.categories = categories; return this; }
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
