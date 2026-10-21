package ar.edu.itba.paw.model.converter;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

import ar.edu.itba.paw.model.Language;

/**
 * Stores a {@link Language} as its ISO 639-1 code, the form every
 * {@code language_code} column holds, instead of the enum name.
 */
@Converter
public class LanguageCodeConverter implements AttributeConverter<Language, String> {

    @Override
    public String convertToDatabaseColumn(final Language language) {
        return language == null ? null : language.getCode();
    }

    @Override
    public Language convertToEntityAttribute(final String code) {
        return code == null ? null : Language.fromCode(code);
    }
}
