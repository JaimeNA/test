package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.TutorSortField;

/**
 * Listing filters, as they travel in the query string of the
 * {@code <form method="get">}. The page only produces values within these
 * constraints, so one that fails to convert or validate is a tampered URL
 * and gets a 400, never a silently different search.
 */
public class TutorSearchForm {

    /** Ends of the price slider. The ceiling means "no cap". */
    private static final String PRICE_FLOOR_VALUE = "2000";
    private static final BigDecimal PRICE_FLOOR = new BigDecimal(PRICE_FLOOR_VALUE);
    private static final BigDecimal DEFAULT_PRICE_CEILING = new BigDecimal("40000");
    private static final BigDecimal PRICE_STEP = new BigDecimal("500");
    /** No tutor's hourly rate can exceed this (see TutorProfileForm.hourlyRate's @Digits(integer = 8)), so neither can a ceiling. */
    private static final String PRICE_CEILING_MAX_VALUE = "99999999.99";
    private static final BigDecimal PRICE_CEILING_MAX = new BigDecimal(PRICE_CEILING_MAX_VALUE);

    private String q;
    private Language language;
    private ProficiencyLevel level;
    /** Id of a neighborhood from the catalog. An unreadable or nonexistent value does not filter. */
    private Long neighborhood;
    private Set<Modality> modalities = Collections.emptySet();
    private Set<TutorCategory> categories = Collections.emptySet();
    /** 0 (Monday) to 6, as in the weekly availability grid. */
    @Min(0)
    @Max(Tutor.DAYS_PER_WEEK - 1)
    private Short day;
    private TimeBand band;
    @DecimalMin(PRICE_FLOOR_VALUE)
    private BigDecimal maxPrice;
    /** Slider ceiling picked by hand (clicking the amount); null uses the default. */
    @DecimalMin(value = PRICE_FLOOR_VALUE, inclusive = false)
    @DecimalMax(PRICE_CEILING_MAX_VALUE)
    private BigDecimal priceCeiling;
    private TutorSortField sort;
    @Min(1)
    private int page = 1;
    /** "Tutors for you": when set, overrides {@link #language}/{@link #level} with the caller's own languages. */
    private boolean forYou;
    /** "My favorites": only the tutors the caller marked as favorite. */
    private boolean favorites;

    public String getQ() { return q == null ? "" : q.trim(); }
    public void setQ(final String q) { this.q = q; }

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public ProficiencyLevel getLevel() { return level; }
    public void setLevel(final ProficiencyLevel level) { this.level = level; }

    public Long getNeighborhood() { return neighborhood; }
    public void setNeighborhood(final Long neighborhood) { this.neighborhood = neighborhood; }

    public Set<Modality> getModalities() { return modalities; }
    public void setModalities(final Set<Modality> modalities) { this.modalities = modalities; }

    public Set<TutorCategory> getCategories() { return categories; }
    public void setCategories(final Set<TutorCategory> categories) { this.categories = categories; }

    public Short getDay() { return day; }
    public void setDay(final Short day) { this.day = day; }

    public TimeBand getBand() { return band; }
    public void setBand(final TimeBand band) { this.band = band; }

    /** Without a value the slider sits at its ceiling, which does not filter. */
    public BigDecimal getMaxPrice() { return maxPrice == null ? getPriceCeiling() : maxPrice; }
    public void setMaxPrice(final BigDecimal maxPrice) { this.maxPrice = maxPrice; }

    /** The slider cannot go past its ceiling. */
    @AssertTrue
    private boolean isMaxPriceWithinCeiling() {
        return maxPrice == null || maxPrice.compareTo(getPriceCeiling()) <= 0;
    }

    public void setPriceCeiling(final BigDecimal priceCeiling) { this.priceCeiling = priceCeiling; }

    public TutorSortField getSort() { return sort == null ? TutorSortField.NEWEST : sort; }
    public void setSort(final TutorSortField sort) { this.sort = sort; }

    public boolean isForYou() { return forYou; }
    public void setForYou(final boolean forYou) { this.forYou = forYou; }

    public boolean isFavorites() { return favorites; }
    public void setFavorites(final boolean favorites) { this.favorites = favorites; }

    /** A page past the last one shows an empty listing that links back to the first. */
    public int getPage() { return page; }
    public void setPage(final int page) { this.page = page; }

    /** Fixed for now: no page-size selector, and no query param can override it. */
    public int getPageSize() { return PageDTO.DEFAULT_PAGE_SIZE; }

    public BigDecimal getPriceFloor() { return PRICE_FLOOR; }

    /** The default, or the ceiling the user picked by hand. */
    public BigDecimal getPriceCeiling() { return priceCeiling == null ? DEFAULT_PRICE_CEILING : priceCeiling; }
    public BigDecimal getPriceCeilingMax() { return PRICE_CEILING_MAX; }
    public BigDecimal getPriceStep() { return PRICE_STEP; }

    /** Only a ceiling picked by hand travels in the URL: the default one is implied. */
    public boolean isPriceCeilingCustom() {
        return getPriceCeiling().compareTo(DEFAULT_PRICE_CEILING) != 0;
    }

    /** If something is filtered, the empty listing offers to clear instead of publish. */
    public boolean isFiltered() {
        return !getQ().isEmpty() || language != null || level != null || neighborhood != null
                || !effectiveModalities().isEmpty() || !categories.isEmpty() || day != null || band != null
                || isPriceCapped() || forYou || favorites;
    }

    /** Neither or both modalities checked are equivalent to not filtering. */
    private Set<Modality> effectiveModalities() {
        return modalities.size() == Modality.values().length ? Collections.emptySet() : modalities;
    }

    /**
     * @param userId the caller, or null if anonymous; it travels in the criteria
     *               only when {@link #isForYou()}, and the service decides what
     *               "tutors for you" means for that user. Same for {@link #isFavorites()}.
     */
    public TutorSearchCriteriaDTO toCriteria(final Long userId) {
        return TutorSearchCriteriaDTO.builder()
                .query(getQ())
                .language(language)
                .minLevel(level)
                .forYouUserId(forYou ? userId : null)
                .favoritesOfUserId(favorites ? userId : null)
                .neighborhoodId(neighborhood)
                .modalities(effectiveModalities())
                .categories(categories)
                .maxHourlyRate(isPriceCapped() ? getMaxPrice() : null)
                .weekday(day)
                .timeBand(band)
                .sortField(getSort())
                .sortDirection(getSort().getDefaultDirection())
                .page(getPage())
                .pageSize(getPageSize())
                .build();
    }

    /** The slider at its ceiling does not filter: it means "any price". */
    public boolean isPriceCapped() {
        return getMaxPrice().compareTo(getPriceCeiling()) < 0;
    }
}
