package ar.edu.itba.paw.model.exceptions;

/** A tutor publication or profile edit chose more categories than {@code TutorCategory.MAX_PER_TUTOR}. */
public class TooManyCategoriesException extends RuntimeException {

    private final int chosen;
    private final int max;

    public TooManyCategoriesException(final int chosen, final int max) {
        super(chosen + " categories chosen, the maximum is " + max);
        this.chosen = chosen;
        this.max = max;
    }

    public int getChosen() {
        return chosen;
    }

    public int getMax() {
        return max;
    }
}
