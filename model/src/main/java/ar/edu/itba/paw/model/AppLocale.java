package ar.edu.itba.paw.model;

import java.util.Locale;

/**
 * The site's supported UI/mail locales. The enum name is what travels in a
 * request (Spring converts on its own, same as {@link Language}); the lowercase
 * {@link #getCode()} is what is persisted in {@code users.locale} and what
 * picks the i18n bundle (the default bundle for EN, the {@code _es} one for ES).
 */
public enum AppLocale {
    ES, EN;

    public String getCode() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The {@link Locale} that renders this language: the one a mail to its user is written in. */
    public Locale toLocale() {
        return Locale.forLanguageTag(getCode());
    }

    /** Inverse of {@link #getCode()}, for reading the {@code locale} column. */
    public static AppLocale fromCode(final String code) {
        return valueOf(code.toUpperCase(Locale.ROOT));
    }

    /**
     * The supported locale with {@code locale}'s language; only the language
     * counts, so "es-AR" is {@link #ES}. Fails for a language the site does not
     * support: the locale resolver never yields one.
     */
    public static AppLocale fromLocale(final Locale locale) {
        return fromCode(locale.getLanguage());
    }
}
