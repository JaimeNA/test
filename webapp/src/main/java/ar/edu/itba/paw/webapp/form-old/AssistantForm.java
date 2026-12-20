package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.dto.TutorRecommendationCriteriaDTO;

/**
 * The search assistant's answers, as they travel in the query string of its
 * {@code <form method="get">}. "No preference" options send an empty value,
 * which Spring binds as null: that answer then adds nothing to the ranking.
 */
public class AssistantForm {

    /** Budget options offered on the last step; "no limit" leaves {@link #maxPrice} null. */
    private static final BigDecimal LOW_BUDGET = new BigDecimal("15000");
    private static final BigDecimal STANDARD_BUDGET = new BigDecimal("20000");

    @NotNull
    private Language language;
    private Set<TutorCategory> categories = Collections.emptySet();
    private ProficiencyLevel level;
    private Modality modality;
    private Set<TimeBand> bands = Collections.emptySet();
    private boolean weekend;
    @Positive
    @DecimalMax("99999999.99")
    private BigDecimal maxPrice;

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public Set<TutorCategory> getCategories() { return categories; }
    public void setCategories(final Set<TutorCategory> categories) { this.categories = categories; }

    public ProficiencyLevel getLevel() { return level; }
    public void setLevel(final ProficiencyLevel level) { this.level = level; }

    public Modality getModality() { return modality; }
    public void setModality(final Modality modality) { this.modality = modality; }

    public Set<TimeBand> getBands() { return bands; }
    public void setBands(final Set<TimeBand> bands) { this.bands = bands; }

    public boolean isWeekend() { return weekend; }
    public void setWeekend(final boolean weekend) { this.weekend = weekend; }

    public BigDecimal getMaxPrice() { return maxPrice; }
    public void setMaxPrice(final BigDecimal maxPrice) { this.maxPrice = maxPrice; }

    public BigDecimal getLowBudget() { return LOW_BUDGET; }
    public BigDecimal getStandardBudget() { return STANDARD_BUDGET; }

    /**
     * @param excludeTutorId the caller's own tutor id, or null if anonymous or
     *                       they have no tutor profile; kept out of the matches
     */
    public TutorRecommendationCriteriaDTO toCriteria(final Long excludeTutorId) {
        return TutorRecommendationCriteriaDTO.builder(language)
                .categories(categories)
                .level(level)
                .modality(modality)
                .timeBands(bands)
                .weekend(weekend)
                .maxHourlyRate(maxPrice)
                .excludeTutorId(excludeTutorId)
                .build();
    }
}
