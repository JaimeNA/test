package ar.edu.itba.paw.model;

/**
 * Idiomas que se pueden ensenar en la plataforma. El codigo ISO 639-1 es lo
 * que viaja a la columna {@code language_code}; el nombre del enum es lo que
 * viaja en el request (Spring convierte solo).
 */
public enum Language {
    EN, PT, IT, FR, DE;

    public String getCode() {
        return name().toLowerCase();
    }
}
