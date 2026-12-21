package ar.edu.itba.paw.webapp.representation;

/**
 * The path of each collection under the API root, defined once: the
 * resources declare them in their {@code @Path} and the representations build
 * their links from them, so a link cannot point somewhere no resource serves.
 */
public final class ApiPaths {

    public static final String TUTORS = "tutors";
    public static final String USERS = "users";
    public static final String RESERVATIONS = "reservations";
    public static final String RECURRING_RESERVATIONS = "recurring-reservations";
    /** A tutor's bookable times: {@code /tutors/{id}/slots}. */
    public static final String SLOTS = "slots";
    public static final String IMAGES = "images";
    public static final String CERTIFICATES = "certificates";
    public static final String REVIEWS = "reviews";
    /** A student's favorite tutor, one per pair: {@code /favorites/{studentId},{tutorId}}. */
    public static final String FAVORITES = "favorites";

    public static final String LANGUAGES = "languages";
    public static final String LEVELS = "levels";
    public static final String CATEGORIES = "categories";
    public static final String NEIGHBORHOODS = "neighborhoods";
    public static final String MODALITIES = "modalities";
    public static final String TIME_BANDS = "time-bands";

    /** The query parameter that filters reviews and certificates by tutor. */
    public static final String TUTOR_FILTER = "tutor";

    private ApiPaths() {
    }
}
