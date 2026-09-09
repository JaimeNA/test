package ar.edu.itba.paw.model;

/**
 * Criterios de ordenamiento validos del listado. Es la whitelist del
 * {@code ORDER BY}: el DAO nunca interpola un nombre de columna que venga del
 * request.
 */
public enum TutorSortField {

    NEWEST(SortDirection.DESC),
    PRICE(SortDirection.ASC),
    NAME(SortDirection.ASC);

    private final SortDirection defaultDirection;

    TutorSortField(final SortDirection defaultDirection) {
        this.defaultDirection = defaultDirection;
    }

    /** Como se lee naturalmente este orden: los mas nuevos primero, el precio de menor a mayor. */
    public SortDirection getDefaultDirection() {
        return defaultDirection;
    }
}
