package ar.edu.itba.paw.webapp.representation;

import ar.edu.itba.paw.model.Modality;

/**
 * How a {@link Modality} is named in the API: stable English identifiers,
 * whatever the model calls them. Being an enum, JAX-RS converts a query
 * parameter to it through {@code valueOf} with no converter of its own.
 */
public enum ApiModality {
    VIRTUAL(Modality.VIRTUAL),
    IN_PERSON(Modality.PRESENCIAL);

    private final Modality modality;

    ApiModality(final Modality modality) {
        this.modality = modality;
    }

    public Modality toModel() {
        return modality;
    }

    public static ApiModality of(final Modality modality) {
        for (final ApiModality value : values()) {
            if (value.modality == modality) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unmapped modality: " + modality);
    }
}
