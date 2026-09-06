package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.TutorSortField;

/**
 * Filtros del listado, tal como viajan en el query string del
 * {@code <form method="get">}. Un parametro que no convierte queda en null y
 * simplemente no filtra: la busqueda nunca falla por un valor inventado en la
 * URL.
 */
public class TutorSearchForm {

    /** Extremos del slider de precio. El tope significa "sin tope". */
    private static final BigDecimal PRICE_FLOOR = new BigDecimal("2000");
    private static final BigDecimal DEFAULT_PRICE_CEILING = new BigDecimal("16000");
    private static final BigDecimal PRICE_STEP = new BigDecimal("500");

    private static final List<Integer> PAGE_SIZE_OPTIONS =
            Collections.unmodifiableList(Arrays.asList(Page.MIN_PAGE_SIZE, Page.DEFAULT_PAGE_SIZE, Page.MAX_PAGE_SIZE));

    private static final short FIRST_WEEKDAY = 0;
    private static final short LAST_WEEKDAY = 6;

    private String q;
    private Language language;
    private ProficiencyLevel level;
    /** Id de un barrio del catálogo. Un valor ilegible o inexistente no filtra. */
    private Long neighborhood;
    private Set<Modality> modalities = Collections.emptySet();
    private Short day;
    private TimeBand band;
    private BigDecimal maxPrice;
    /** Techo del slider elegido a mano (clickeando el numero); null usa el default. */
    private BigDecimal priceCeiling;
    private TutorSortField sort;
    private int page;
    private int pageSize;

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

    /** Una pagina fuera de rango o ilegible muestra la primera, nunca un error. */
    public int getPage() { return Math.max(page, 1); }
    public void setPage(final int page) { this.page = page; }

    public int getPageSize() {
        if (pageSize < Page.MIN_PAGE_SIZE || pageSize > Page.MAX_PAGE_SIZE) {
            return Page.DEFAULT_PAGE_SIZE;
        }
        return pageSize;
    }
    public void setPageSize(final int pageSize) { this.pageSize = pageSize; }

    /** Tamanios de pagina que ofrece el selector, todos dentro de lo que acepta {@link Page}. */
    public List<Integer> getPageSizeOptions() { return PAGE_SIZE_OPTIONS; }

    public BigDecimal getPriceFloor() { return PRICE_FLOOR; }

    /** El default, o el techo que el usuario haya elegido a mano (siempre > piso). */
    public BigDecimal getPriceCeiling() {
        return priceCeiling != null && priceCeiling.compareTo(PRICE_FLOOR) > 0 ? priceCeiling : DEFAULT_PRICE_CEILING;
    }
    public BigDecimal getPriceStep() { return PRICE_STEP; }

    /** Si hay algo filtrado, el listado vacio ofrece limpiar en vez de publicar. */
    public boolean isFiltered() {
        return !getQ().isEmpty() || language != null || level != null || neighborhood != null
                || !effectiveModalities().isEmpty() || getDay() != null || band != null || isPriceCapped();
    }

    /** Ninguna o las dos modalidades tildadas equivalen a no filtrar. */
    private Set<Modality> effectiveModalities() {
        return modalities.size() == Modality.values().length ? Collections.emptySet() : modalities;
    }

    public TutorSearchCriteria toCriteria(final Language queryLanguage) {
        return TutorSearchCriteria.builder()
                .query(getQ())
                .queryLanguage(queryLanguage)
                .language(language)
                .minLevel(level)
                .neighborhoodId(neighborhood)
                .modalities(effectiveModalities())
                .maxHourlyRate(isPriceCapped() ? getMaxPrice() : null)
                .weekday(getDay())
                .timeBand(band)
                .sortField(getSort())
                .sortDirection(getSort().getDefaultDirection())
                .page(getPage())
                .pageSize(getPageSize())
                .build();
    }

    /** El slider en su tope no filtra: es "cualquier precio". */
    public boolean isPriceCapped() {
        return getMaxPrice().compareTo(getPriceCeiling()) < 0;
    }
}
