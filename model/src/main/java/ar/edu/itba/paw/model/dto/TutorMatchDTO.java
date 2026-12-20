package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Tutor;

/**
 * A tutor found by the search, with their affinity to the student's
 * preferences: a percentage (0–100) computed in SQL by counting how many of
 * them the tutor meets. Null when the search is not sorted by affinity.
 */
public class TutorMatchDTO {

    private final Tutor tutor;
    private final Integer affinityPercent;
    private final RatingSummaryDTO rating;

    public TutorMatchDTO(final Tutor tutor, final Integer affinityPercent) {
        this(tutor, affinityPercent, RatingSummaryDTO.EMPTY);
    }

    public TutorMatchDTO(final Tutor tutor, final Integer affinityPercent, final RatingSummaryDTO rating) {
        this.tutor = tutor;
        this.affinityPercent = affinityPercent;
        this.rating = rating == null ? RatingSummaryDTO.EMPTY : rating;
    }

    public Tutor getTutor() {
        return tutor;
    }

    public Integer getAffinityPercent() {
        return affinityPercent;
    }

    public RatingSummaryDTO getRating() {
        return rating;
    }

    public TutorMatchDTO withRating(final RatingSummaryDTO rating) {
        return new TutorMatchDTO(tutor, affinityPercent, rating);
    }
}
