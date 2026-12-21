package ar.edu.itba.paw.webapp.representation;

/**
 * The media type of each representation, versioned: a resource declares it in
 * {@code @Produces}/{@code @Consumes}, and another shape of the same resource
 * (a summary for a listing) is another media type asked with {@code Accept}
 * on the same URI, never another endpoint.
 */
public final class ApiMediaTypes {

    /** A tutor's full profile: its page, and what a tutor edits. */
    public static final String ROOT = "application/vnd.parla.root.v1+json";
    public static final String TUTOR = "application/vnd.parla.tutor.v1+json";

    /** A tutor as a listing shows it: the search, favorites and the assistant. */
    public static final String TUTOR_SUMMARY = "application/vnd.parla.tutor-summary.v1+json";

    /** A block of a tutor's agenda on a concrete day, free or taken: what a student books. */
    public static final String SLOT = "application/vnd.parla.slot.v1+json";

    /** A single class between a student and a tutor. */
    public static final String RESERVATION = "application/vnd.parla.reservation.v1+json";

    /** A weekly class: the same slot every week, from its first class on. */
    public static final String RECURRING_RESERVATION = "application/vnd.parla.recurring-reservation.v1+json";

    /** That a student marked a tutor as favorite. */
    public static final String FAVORITE = "application/vnd.parla.favorite.v1+json";
    /** An entry of a fixed catalog: languages, levels, categories, modalities. */
    public static final String CATALOG_ITEM = "application/vnd.parla.catalog-item.v1+json";
    public static final String TIME_BAND = "application/vnd.parla.time-band.v1+json";
    public static final String NEIGHBORHOOD = "application/vnd.parla.neighborhood.v1+json";

    /** Every error of the API (RFC 7807). */
    public static final String PROBLEM = "application/problem+json";
    /** A JSON merge patch (RFC 7396): the fields it carries replace the resource's. */
    public static final String MERGE_PATCH = "application/merge-patch+json";

    /** A users's email. Used for the reset password flow */
    public static final String USER_FORGOT_PASSWORD = "application/vnd.parla.user-forgot-password.v1+json";
    public static final String USER_RESET_PASSWORD = "application/vnd.parla.user-reset-password.v1+json";

    private ApiMediaTypes() {
    }
}
