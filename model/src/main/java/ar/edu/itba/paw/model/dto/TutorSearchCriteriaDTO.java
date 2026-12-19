package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.SortDirection;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorSortField;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Combinable filters of the tutor search. All are optional: the ones left
 * null (or empty, for collections) add no clause to the SQL. The web layer
 * builds one from the request, the service completes what depends on the
 * data (the language the free text names, the languages a student learns),
 * and the DAO turns it into dynamic SQL. The {@link #preferences} only weigh
 * when sorting by {@link TutorSortField#AFFINITY}: they never leave a tutor out.
 */
public class TutorSearchCriteriaDTO {

    private final String query;
    private final Language queryLanguage;
    private final Language language;
    private final ProficiencyLevel minLevel;
    private final Set<Modality> modalities;
    private final Set<TutorCategory> categories;
    /**
     * (language, level) pairs a student is learning ("tutors for you"): matches a
     * tutor teaching any of them, same rule as {@link #minLevel} per pair. Ignored
     * when empty; independent of {@link #language}/{@link #minLevel}. Filled in by
     * the service from {@link #suggestedForUserId}, not by the web layer.
     */
    private final List<StudentLanguage> studentLanguages;
    /** The student the tutors are suggested for ("tutors for you"), or null. Never listed themself. */
    private final Long suggestedForUserId;
    /** When set, only the tutors this student marked as favorite. */
    private final Long favoritedByUserId;
    /** When set, this user's own tutor profile is left out. */
    private final Long excludeUserId;
    private final Long neighborhoodId;
    private final BigDecimal maxHourlyRate;
    private final Short weekday;
    private final TimeBand timeBand;
    private final TutorPreferencesDTO preferences;
    private final TutorSortField sortField;
    private final SortDirection sortDirection;
    private final int page;
    private final int pageSize;

    private TutorSearchCriteriaDTO(Builder b) {
        this.query = b.query;
        this.queryLanguage = b.queryLanguage;
        this.language = b.language;
        this.minLevel = b.minLevel;
        this.modalities = Collections.unmodifiableSet(b.modalities);
        this.categories = Collections.unmodifiableSet(b.categories);
        this.studentLanguages = Collections.unmodifiableList(b.studentLanguages);
        this.suggestedForUserId = b.suggestedForUserId;
        this.favoritedByUserId = b.favoritedByUserId;
        this.excludeUserId = b.excludeUserId;
        this.neighborhoodId = b.neighborhoodId;
        this.maxHourlyRate = b.maxHourlyRate;
        this.weekday = b.weekday;
        this.timeBand = b.timeBand;
        this.preferences = b.preferences;
        this.sortField = b.sortField;
        this.sortDirection = b.sortDirection;
        this.page = b.page;
        this.pageSize = b.pageSize;
    }

    public Builder toBuilder() {
        return new Builder()
                .query(query)
                .queryLanguage(queryLanguage)
                .language(language)
                .minLevel(minLevel)
                .modalities(modalities)
                .categories(categories)
                .studentLanguages(studentLanguages)
                .suggestedForUserId(suggestedForUserId)
                .favoritedByUserId(favoritedByUserId)
                .excludeUserId(excludeUserId)
                .neighborhoodId(neighborhoodId)
                .maxHourlyRate(maxHourlyRate)
                .weekday(weekday)
                .timeBand(timeBand)
                .preferences(preferences)
                .sortField(sortField)
                .sortDirection(sortDirection)
                .page(page)
                .pageSize(pageSize);
    }

    public TutorSearchCriteriaDTO withQueryLanguage(final Language queryLanguage) {
        return toBuilder().queryLanguage(queryLanguage).build();
    }

    public boolean isSortedByAffinity() {
        return sortField == TutorSortField.AFFINITY;
    }

    public String getQuery() { return query; }
    public Language getQueryLanguage() { return queryLanguage; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public Set<Modality> getModalities() { return modalities; }
    public Set<TutorCategory> getCategories() { return categories; }
    public List<StudentLanguage> getStudentLanguages() { return studentLanguages; }
    public Long getSuggestedForUserId() { return suggestedForUserId; }
    public Long getFavoritedByUserId() { return favoritedByUserId; }
    public Long getExcludeUserId() { return excludeUserId; }
    public Long getNeighborhoodId() { return neighborhoodId; }
    public BigDecimal getMaxHourlyRate() { return maxHourlyRate; }
    public Short getWeekday() { return weekday; }
    public TimeBand getTimeBand() { return timeBand; }
    public TutorPreferencesDTO getPreferences() { return preferences; }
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
        private Long suggestedForUserId;
        private Long favoritedByUserId;
        private Long excludeUserId;
        private Long neighborhoodId;
        private BigDecimal maxHourlyRate;
        private Short weekday;
        private TimeBand timeBand;
        private TutorPreferencesDTO preferences = TutorPreferencesDTO.NONE;
        private TutorSortField sortField = TutorSortField.NEWEST;
        private SortDirection sortDirection = SortDirection.DESC;
        private int page = 1;
        private int pageSize = PageDTO.DEFAULT_PAGE_SIZE;

        private Builder() { }

        public Builder query(String query) { this.query = query; return this; }
        public Builder queryLanguage(Language queryLanguage) { this.queryLanguage = queryLanguage; return this; }
        public Builder language(Language language) { this.language = language; return this; }
        public Builder minLevel(ProficiencyLevel minLevel) { this.minLevel = minLevel; return this; }
        public Builder modalities(Set<Modality> modalities) { this.modalities = modalities; return this; }
        public Builder studentLanguages(List<StudentLanguage> studentLanguages) { this.studentLanguages = studentLanguages; return this; }
        public Builder suggestedForUserId(Long suggestedForUserId) { this.suggestedForUserId = suggestedForUserId; return this; }
        public Builder favoritedByUserId(Long favoritedByUserId) { this.favoritedByUserId = favoritedByUserId; return this; }
        public Builder excludeUserId(Long excludeUserId) { this.excludeUserId = excludeUserId; return this; }
        public Builder neighborhoodId(Long neighborhoodId) { this.neighborhoodId = neighborhoodId; return this; }
        public Builder categories(Set<TutorCategory> categories) { this.categories = categories; return this; }
        public Builder maxHourlyRate(BigDecimal maxHourlyRate) { this.maxHourlyRate = maxHourlyRate; return this; }
        public Builder weekday(Short weekday) { this.weekday = weekday; return this; }
        public Builder timeBand(TimeBand timeBand) { this.timeBand = timeBand; return this; }
        public Builder preferences(TutorPreferencesDTO preferences) { this.preferences = preferences; return this; }
        public Builder sortField(TutorSortField sortField) { this.sortField = sortField; return this; }
        public Builder sortDirection(SortDirection sortDirection) { this.sortDirection = sortDirection; return this; }
        public Builder page(int page) { this.page = page; return this; }
        public Builder pageSize(int pageSize) { this.pageSize = pageSize; return this; }

        public TutorSearchCriteriaDTO build() { return new TutorSearchCriteriaDTO(this); }
    }
}
