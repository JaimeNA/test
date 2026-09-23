package ar.edu.itba.paw.model;

/**
 * Idiomas que se pueden ensenar en la plataforma. El codigo ISO 639-1 es lo
 * que viaja a la columna {@code language_code}; el nombre del enum es lo que
 * viaja en el request (Spring convierte solo).
 */
public enum Language {
    EN, PT, IT, FR, DE, ES;

    public String getCode() {
        return name().toLowerCase();
    }

    /** Inversa de {@link #getCode()}, para leer la columna {@code language_code}. */
    public static Language fromCode(final String code) {
        return valueOf(code.toUpperCase());
    }
}
