package ar.edu.itba.paw.model;

/**
 * The site's supported UI/mail locales. The enum name is what travels in a
 * request (Spring converts on its own, same as {@link Language}); the lowercase
 * {@link #getCode()} is what is persisted in {@code users.locale} and what
 * picks the i18n bundle (the default bundle for ES, {@code messages_en.properties}
 * for EN).
 */
public enum AppLocale {
    ES, EN;

    public String getCode() {
        return name().toLowerCase();
    }

    /** Inverse of {@link #getCode()}, for reading the {@code locale} column. */
    public static AppLocale fromCode(final String code) {
        return valueOf(code.toUpperCase());
    }
}
