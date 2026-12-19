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

    public TutorMatchDTO(final Tutor tutor, final Integer affinityPercent) {
        this.tutor = tutor;
        this.affinityPercent = affinityPercent;
    }

    public Tutor getTutor() {
        return tutor;
    }

    public Integer getAffinityPercent() {
        return affinityPercent;
    }
}
