package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.constraints.Digits;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;
import javax.ws.rs.QueryParam;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.SortDirection;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.TutorPreferencesDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.webapp.representation.ApiModality;
import ar.edu.itba.paw.webapp.representation.Weekdays;

/**
 * The query string of {@code GET /tutors}, injected with {@code @BeanParam}.
 * The filters leave tutors out; the {@code pref*} parameters only weigh when
 * sorting by affinity (the search assistant). JAX-RS converts each value
 * (enums by name, collections from repeated parameters) and Bean Validation
 * checks the rest, so a value that fails either is a 400.
 */
public class TutorSearchForm {

    /**
     * Sorting names the field, as {@code sort=-lastReportedAt} does elsewhere in
     * the API. Each field has its natural order (newest first, cheapest first,
     * A to Z, most affine first) and a leading {@code -} reverses it.
     */
    private static final String SORT_FIELDS = "-?(newest|price|name|affinity)";
    private static final String REVERSE_PREFIX = "-";
    /** No tutor's hourly rate can exceed this (see the tutor form's hourlyRate). */
    private static final int PRICE_INTEGER_DIGITS = 8;
    private static final int PRICE_FRACTION_DIGITS = 2;

    @QueryParam("q")
    private String q;

    @QueryParam("language")
    private Language language;

    /** The lowest level the tutor must teach up to. */
    @QueryParam("level")
    private ProficiencyLevel level;

    @QueryParam("modality")
    private Set<ApiModality> modalities;

    @QueryParam("category")
    private Set<TutorCategory> categories;

    /** Id of a neighborhood from the catalog. */
    @QueryParam("neighborhood")
    private Long neighborhood;

    @QueryParam("weekday")
    private DayOfWeek weekday;

    @QueryParam("timeBand")
    private TimeBand timeBand;

    @QueryParam("maxPrice")
    @Positive
    @Digits(integer = PRICE_INTEGER_DIGITS, fraction = PRICE_FRACTION_DIGITS)
    private BigDecimal maxPrice;

    /** Only the tutors this user marked as favorite. */
    @QueryParam("favoritedBy")
    private Long favoritedBy;

    /** "Tutors for you": the ones teaching what this user learns. */
    @QueryParam("suggestedFor")
    private Long suggestedFor;

    /** Leaves this user's own tutor profile out. */
    @QueryParam("excludeUser")
    private Long excludeUser;

    @QueryParam("prefLevel")
    private ProficiencyLevel prefLevel;

    @QueryParam("prefModality")
    private ApiModality prefModality;

    @QueryParam("prefCategory")
    private Set<TutorCategory> prefCategories;

    @QueryParam("prefTimeBand")
    private Set<TimeBand> prefTimeBands;

    @QueryParam("prefWeekend")
    private boolean prefWeekend;

    @QueryParam("prefMaxPrice")
    @Positive
    @Digits(integer = PRICE_INTEGER_DIGITS, fraction = PRICE_FRACTION_DIGITS)
    private BigDecimal prefMaxPrice;

    @QueryParam("sort")
    @Pattern(regexp = SORT_FIELDS)
    private String sort;

    /** A page past the last one is an empty list, not an error. */
    @QueryParam("page")
    @Min(1)
    private Integer page;

    @QueryParam("pageSize")
    @Min(1)
    @Max(PageDTO.MAX_PAGE_SIZE)
    private Integer pageSize;

    /** Blank text does not filter. */
    public String getQ() {
        return q == null || q.trim().isEmpty() ? null : q.trim();
    }

    public TutorSortField getSortField() {
        if (sort == null) {
            return TutorSortField.NEWEST;
        }
        final String field = isReversed() ? sort.substring(REVERSE_PREFIX.length()) : sort;
        return TutorSortField.valueOf(field.toUpperCase(Locale.ROOT));
    }

    public SortDirection getSortDirection() {
        final SortDirection natural = getSortField().getDefaultDirection();
        if (!isReversed()) {
            return natural;
        }
        return natural == SortDirection.ASC ? SortDirection.DESC : SortDirection.ASC;
    }

    private boolean isReversed() {
        return sort != null && sort.startsWith(REVERSE_PREFIX);
    }

    public int getPage() {
        return page == null ? 1 : page;
    }

    public int getPageSize() {
        return pageSize == null ? PageDTO.DEFAULT_PAGE_SIZE : pageSize;
    }

    /** Read by the access rule: only that user may ask for their favorites. */
    public Long getFavoritedBy() {
        return favoritedBy;
    }

    /** Read by the access rule: only that user may ask for their suggestions. */
    public Long getSuggestedFor() {
        return suggestedFor;
    }

    public TutorSearchCriteriaDTO toCriteria() {
        return TutorSearchCriteriaDTO.builder()
                .query(getQ())
                .language(language)
                .minLevel(level)
                .modalities(toModel(modalities))
                .categories(orEmpty(categories))
                .neighborhoodId(neighborhood)
                .weekday(weekday == null ? null : Weekdays.toModel(weekday))
                .timeBand(timeBand)
                .maxHourlyRate(maxPrice)
                .favoritedByUserId(favoritedBy)
                .suggestedForUserId(suggestedFor)
                .excludeUserId(excludeUser)
                .preferences(toPreferences())
                .sortField(getSortField())
                .sortDirection(getSortDirection())
                .page(getPage())
                .pageSize(getPageSize())
                .build();
    }

    private TutorPreferencesDTO toPreferences() {
        return TutorPreferencesDTO.builder()
                .level(prefLevel)
                .modality(prefModality == null ? null : prefModality.toModel())
                .categories(orEmpty(prefCategories))
                .timeBands(orEmpty(prefTimeBands))
                .weekend(prefWeekend)
                .maxHourlyRate(prefMaxPrice)
                .build();
    }

    private static Set<Modality> toModel(final Set<ApiModality> modalities) {
        return orEmpty(modalities).stream().map(ApiModality::toModel).collect(Collectors.toSet());
    }

    /** A parameter that did not come is injected as null or as an empty set, depending on the container. */
    private static <T> Set<T> orEmpty(final Set<T> values) {
        return values == null ? Collections.emptySet() : values;
    }
}
