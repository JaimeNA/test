package ar.edu.itba.paw.webapp.providers;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

import javax.ws.rs.ext.ParamConverter;
import javax.ws.rs.ext.ParamConverterProvider;
import javax.ws.rs.ext.Provider;

/**
 * Lets a parameter be an instant: ISO-8601 with its offset ({@code 2026-12-21T09:00:00-03:00} or
 * {@code ...Z}). JAX-RS only converts types with a {@code valueOf} or {@code fromString}. A value
 * that does not parse is an invalid parameter: a 400. In a query string the {@code +} of an offset
 * travels encoded ({@code %2B}), or it is read as a space.
 */
@Provider
public class OffsetDateTimeParamConverterProvider implements ParamConverterProvider {

    private static final ParamConverter<OffsetDateTime> CONVERTER = new ParamConverter<OffsetDateTime>() {
        @Override
        public OffsetDateTime fromString(final String value) {
            if (value == null) {
                throw new IllegalArgumentException("No value to convert");
            }
            return OffsetDateTime.parse(value);
        }

        @Override
        public String toString(final OffsetDateTime value) {
            return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value);
        }
    };

    @Override
    @SuppressWarnings("unchecked")
    public <T> ParamConverter<T> getConverter(final Class<T> rawType, final Type genericType,
                                              final Annotation[] annotations) {
        return rawType == OffsetDateTime.class ? (ParamConverter<T>) CONVERTER : null;
    }
}
