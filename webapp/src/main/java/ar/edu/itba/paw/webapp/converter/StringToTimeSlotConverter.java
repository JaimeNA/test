package ar.edu.itba.paw.webapp.converter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.convert.converter.Converter;

import ar.edu.itba.paw.model.TimeSlot;

/**
 * Convierte las claves "dia-bloque" que manda la grilla semanal (mismo formato
 * que {@link TimeSlot#toString()}) al tipo de dominio, para que los
 * controllers reciban {@code TimeSlot} y no strings a parsear a mano.
 */
public class StringToTimeSlotConverter implements Converter<String, TimeSlot> {

    private static final Pattern SLOT_KEY = Pattern.compile("(\\d{1,2})-(\\d{1,2})");

    @Override
    public TimeSlot convert(final String source) {
        final Matcher matcher = SLOT_KEY.matcher(source.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Bloque horario invalido: " + source);
        }
        return new TimeSlot(Short.parseShort(matcher.group(1)), Short.parseShort(matcher.group(2)));
    }
}
