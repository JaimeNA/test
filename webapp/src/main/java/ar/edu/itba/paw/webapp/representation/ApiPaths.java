package ar.edu.itba.paw.webapp.representation;

/**
 * The path of each collection under the API root, defined once: the
 * resources declare them in their {@code @Path} and the representations build
 * their links from them, so a link cannot point somewhere no resource serves.
 */
public final class ApiPaths {

    public static final String LANGUAGES = "languages";
    public static final String LEVELS = "levels";
    public static final String CATEGORIES = "categories";
    public static final String NEIGHBORHOODS = "neighborhoods";
    public static final String MODALITIES = "modalities";
    public static final String TIME_BANDS = "time-bands";

    private ApiPaths() {
    }
}
