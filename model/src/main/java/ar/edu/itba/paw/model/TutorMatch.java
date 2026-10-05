package ar.edu.itba.paw.model;

/**
 * A tutor paired with their affinity score relative to a student's search
 * criteria. The score is a percentage (0–100) computed in SQL by counting
 * how many criteria the tutor satisfies.
 */
public class TutorMatch {

    private final Tutor tutor;
    private final int affinityPercent;

    public TutorMatch(final Tutor tutor, final int affinityPercent) {
        this.tutor = tutor;
        this.affinityPercent = affinityPercent;
    }

    public Tutor getTutor() {
        return tutor;
    }

    public int getAffinityPercent() {
        return affinityPercent;
    }
}
