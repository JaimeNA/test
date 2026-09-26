package ar.edu.itba.paw.model;

/**
 * Languages that can be taught on the platform. The ISO 639-1 code is what
 * goes into the {@code language_code} column; the enum name is what travels
 * in the request (Spring converts it on its own). Declaration order is the
 * order in which the languages are listed in the UI.
 */
public enum Language {
    EN, PT, IT, FR, DE, ES, ZH, JA, KO, RU, GN;

    public String getCode() {
        return name().toLowerCase();
    }

    /** Inverse of {@link #getCode()}, to read the {@code language_code} column. */
    public static Language fromCode(final String code) {
        return valueOf(code.toUpperCase());
    }
}
