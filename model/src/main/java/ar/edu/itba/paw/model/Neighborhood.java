package ar.edu.itba.paw.model;

import java.util.Objects;

/**
 * A neighborhood ("barrio") of the Autonomous City of Buenos Aires. Catalog
 * data: the 48 official neighborhoods are seeded by {@code schema.sql} and
 * never written by the application, so a tutor's location is always one of a
 * closed, known set instead of free text.
 */
public class Neighborhood {

    private final long id;
    private final String name;

    public Neighborhood(final long id, final String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Neighborhood)) return false;
        return id == ((Neighborhood) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Neighborhood{id=" + id + ", name=" + name + "}";
    }
}
