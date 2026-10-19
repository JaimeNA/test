package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.TutorSortField;

/**
 * Listing filters, as they travel in the query string of the
 * {@code <form method="get">}. A parameter that fails to convert is left
 * null and simply does not filter: the search never fails because of a
 * bogus value in the URL.
 */
public class TutorSearchForm {

    /** Ends of the price slider. The ceiling means "no cap". */
    private static final BigDecimal PRICE_FLOOR = new BigDecimal("2000");
    private static final BigDecimal DEFAULT_PRICE_CEILING = new BigDecimal("40000");
    private static final BigDecimal PRICE_STEP = new BigDecimal("500");
    /** No tutor's hourly rate can exceed this (see TutorProfileForm.hourlyRate's @Digits(integer = 8)); anything above is a bogus value, not a real ceiling. */
    private static final BigDecimal PRICE_CEILING_MAX = new BigDecimal("99999999.99");

    private static final short FIRST_WEEKDAY = 0;
    private static final short LAST_WEEKDAY = 6;

    private String q;
    private Language language;
    private ProficiencyLevel level;
    /** Id of a neighborhood from the catalog. An unreadable or nonexistent value does not filter. */
    private Long neighborhood;
    private Set<Modality> modalities = Collections.emptySet();
    private Set<TutorCategory> categories = Collections.emptySet();
    private Short day;
    private TimeBand band;
    private BigDecimal maxPrice;
    /** Slider ceiling picked by hand (clicking the amount); null uses the default. */
    private BigDecimal priceCeiling;
    private TutorSortField sort;
    private int page;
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

    public Short getDay() {
        return day != null && day >= FIRST_WEEKDAY && day <= LAST_WEEKDAY ? day : null;
    }
    public void setDay(final Short day) { this.day = day; }

    public TimeBand getBand() { return band; }
    public void setBand(final TimeBand band) { this.band = band; }

    public BigDecimal getMaxPrice() {
        final BigDecimal ceiling = getPriceCeiling();
        return maxPrice == null || maxPrice.compareTo(ceiling) > 0 ? ceiling : maxPrice;
    }
    public void setMaxPrice(final BigDecimal maxPrice) { this.maxPrice = maxPrice; }

    public void setPriceCeiling(final BigDecimal priceCeiling) { this.priceCeiling = priceCeiling; }

    public TutorSortField getSort() { return sort == null ? TutorSortField.NEWEST : sort; }
    public void setSort(final TutorSortField sort) { this.sort = sort; }

    public boolean isForYou() { return forYou; }
    public void setForYou(final boolean forYou) { this.forYou = forYou; }

    public boolean isFavorites() { return favorites; }
    public void setFavorites(final boolean favorites) { this.favorites = favorites; }

    /** A page out of range or unreadable shows the first one, never an error. */
    public int getPage() { return Math.max(page, 1); }
    public void setPage(final int page) { this.page = page; }

    /** Fixed for now: no page-size selector, and no query param can override it. */
    public int getPageSize() { return PageDTO.DEFAULT_PAGE_SIZE; }

    public BigDecimal getPriceFloor() { return PRICE_FLOOR; }

    /** The default, or the ceiling the user picked by hand (always > floor). */
    public BigDecimal getPriceCeiling() {
        return priceCeiling != null && priceCeiling.compareTo(PRICE_FLOOR) > 0
                && priceCeiling.compareTo(PRICE_CEILING_MAX) <= 0
                ? priceCeiling : DEFAULT_PRICE_CEILING;
    }
    public BigDecimal getPriceStep() { return PRICE_STEP; }

    /** Only a ceiling picked by hand travels in the URL: the default one is implied. */
    public boolean isPriceCeilingCustom() {
        return getPriceCeiling().compareTo(DEFAULT_PRICE_CEILING) != 0;
    }

    /** If something is filtered, the empty listing offers to clear instead of publish. */
    public boolean isFiltered() {
        return !getQ().isEmpty() || language != null || level != null || neighborhood != null
                || !effectiveModalities().isEmpty() || !categories.isEmpty() || getDay() != null || band != null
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
                .weekday(getDay())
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
