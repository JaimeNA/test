package ar.edu.itba.paw.model.converter;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

import ar.edu.itba.paw.model.AppLocale;

/**
 * Stores an {@link AppLocale} as its lowercase code ("es", "en"), the form
 * {@code users.locale} holds, instead of the enum name.
 */
@Converter
public class AppLocaleCodeConverter implements AttributeConverter<AppLocale, String> {

    @Override
    public String convertToDatabaseColumn(final AppLocale locale) {
        return locale == null ? null : locale.getCode();
    }

    @Override
    public AppLocale convertToEntityAttribute(final String code) {
        return code == null ? null : AppLocale.fromCode(code);
    }
}
