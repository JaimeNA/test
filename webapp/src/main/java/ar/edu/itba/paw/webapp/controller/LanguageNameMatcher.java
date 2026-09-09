package ar.edu.itba.paw.webapp.controller;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Language;

/**
 * Matchea el texto libre de la busqueda contra el nombre de un idioma (p.ej.
 * "aleman" -> {@link Language#DE}), para que buscar por idioma no dependa de
 * que este en el nombre o la presentacion del tutor.
 *
 * Compara contra los dos locales soportados (no el de la request): alguien en
 * un browser en ingles puede seguir escribiendo el nombre en espaniol.
 */
@Component
public class LanguageNameMatcher {

    private static final List<Locale> SUPPORTED_LOCALES = Arrays.asList(Locale.of("es"), Locale.ENGLISH);
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}");

    private final MessageSource messageSource;

    @Autowired
    public LanguageNameMatcher(final MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /** Busca, entre las palabras de {@code text}, alguna que sea el nombre completo de un idioma. */
    public Optional<Language> match(final String text) {
        if (text == null || text.trim().isEmpty()) {
            return Optional.empty();
        }
        for (final String word : text.trim().split("\\s+")) {
            final String needle = normalize(word);
            for (final Language language : Language.values()) {
                if (matchesName(language, needle)) {
                    return Optional.of(language);
                }
            }
        }
        return Optional.empty();
    }

    private boolean matchesName(final Language language, final String needle) {
        for (final Locale locale : SUPPORTED_LOCALES) {
            if (needle.equals(normalize(nameOf(language, locale)))) {
                return true;
            }
        }
        return false;
    }

    private String nameOf(final Language language, final Locale locale) {
        try {
            return messageSource.getMessage("language." + language, null, locale);
        } catch (final NoSuchMessageException e) {
            return "";
        }
    }

    private static String normalize(final String value) {
        final String decomposed = Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return COMBINING_MARKS.matcher(decomposed).replaceAll("");
    }
}
