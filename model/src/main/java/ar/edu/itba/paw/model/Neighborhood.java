package ar.edu.itba.paw.model;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * A neighborhood ("barrio") of the Autonomous City of Buenos Aires. Catalog
 * data: the 48 official neighborhoods are seeded by {@code schema.sql} and
 * never written by the application, so a tutor's location is always one of a
 * closed, known set instead of free text. The ids are part of that seed, so
 * none is generated.
 */
@Entity
@Table(name = "neighborhoods")
public class Neighborhood {

    @Id
    @Column(name = "neighborhood_id")
    private long id;

    @Column(length = 60, nullable = false, unique = true)
    private String name;

    protected Neighborhood() {
        // For Hibernate.
    }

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

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Neighborhood)) return false;
        return getId() == ((Neighborhood) o).getId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "Neighborhood{id=" + id + ", name=" + name + "}";
    }
}
