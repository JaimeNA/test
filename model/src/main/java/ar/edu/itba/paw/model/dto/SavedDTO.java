package ar.edu.itba.paw.model.dto;

/**
 * What an operation that creates or replaces an entity at a known id stored,
 * and whether it created it: the web answers 201 for a new entity and 200 for
 * a replaced one.
 */
public final class SavedDTO<T> {

    private final T value;
    private final boolean created;

    private SavedDTO(final T value, final boolean created) {
        this.value = value;
        this.created = created;
    }

    public static <T> SavedDTO<T> created(final T value) {
        return new SavedDTO<>(value, true);
    }

    public static <T> SavedDTO<T> replaced(final T value) {
        return new SavedDTO<>(value, false);
    }

    public T getValue() {
        return value;
    }

    public boolean isCreated() {
        return created;
    }
}
