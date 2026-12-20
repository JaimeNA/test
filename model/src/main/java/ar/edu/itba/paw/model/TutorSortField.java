package ar.edu.itba.paw.model;

/**
 * The valid sort criteria for the listing. This is the {@code ORDER BY}
 * whitelist: the DAO never interpolates a column name that comes from the
 * request.
 */
public enum TutorSortField {

    NEWEST(SortDirection.DESC),
    PRICE(SortDirection.ASC),
    NAME(SortDirection.ASC),
    /** How many of the student's preferences the tutor meets (see TutorPreferencesDTO). */
    AFFINITY(SortDirection.DESC);

    private final SortDirection defaultDirection;

    TutorSortField(final SortDirection defaultDirection) {
        this.defaultDirection = defaultDirection;
    }

    /** How this order reads naturally: newest first, price from lowest to highest. */
    public SortDirection getDefaultDirection() {
        return defaultDirection;
    }
}
