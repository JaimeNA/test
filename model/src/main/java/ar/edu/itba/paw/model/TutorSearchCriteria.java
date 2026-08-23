package ar.edu.itba.paw.model;

import java.math.BigDecimal;

public class TutorSearchCriteria {

    private final String languageCode;
    private final ProficiencyLevel minLevel;
    private final BigDecimal minHourlyRate;
    private final BigDecimal maxHourlyRate;
    private final TutorSortField sortField;
    private final SortDirection sortDirection;
    private final int page;
    private final int pageSize;

    private TutorSearchCriteria(Builder b) {
        this.languageCode = b.languageCode;
        this.minLevel = b.minLevel;
        this.minHourlyRate = b.minHourlyRate;
        this.maxHourlyRate = b.maxHourlyRate;
        this.sortField = b.sortField;
        this.sortDirection = b.sortDirection;
        this.page = b.page;
        this.pageSize = b.pageSize;
    }

    public String getLanguageCode() { return languageCode; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public BigDecimal getMinHourlyRate() { return minHourlyRate; }
    public BigDecimal getMaxHourlyRate() { return maxHourlyRate; }
    public TutorSortField getSortField() { return sortField; }
    public SortDirection getSortDirection() { return sortDirection; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String languageCode;
        private ProficiencyLevel minLevel;
        private BigDecimal minHourlyRate;
        private BigDecimal maxHourlyRate;
        private TutorSortField sortField = TutorSortField.NEWEST;
        private SortDirection sortDirection = SortDirection.DESC;
        private int page = 1;
        private int pageSize = Page.DEFAULT_PAGE_SIZE;

        private Builder() { }

        public Builder languageCode(String languageCode) { this.languageCode = languageCode; return this; }
        public Builder minLevel(ProficiencyLevel minLevel) { this.minLevel = minLevel; return this; }
        public Builder minHourlyRate(BigDecimal minHourlyRate) { this.minHourlyRate = minHourlyRate; return this; }
        public Builder maxHourlyRate(BigDecimal maxHourlyRate) { this.maxHourlyRate = maxHourlyRate; return this; }
        public Builder sortField(TutorSortField sortField) { this.sortField = sortField; return this; }
        public Builder sortDirection(SortDirection sortDirection) { this.sortDirection = sortDirection; return this; }
        public Builder page(int page) { this.page = page; return this; }
        public Builder pageSize(int pageSize) { this.pageSize = pageSize; return this; }

        public TutorSearchCriteria build() { return new TutorSearchCriteria(this); }
    }
}
