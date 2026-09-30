package ar.edu.itba.paw.model;

/**
 * What a tutor specializes in. A tutor picks up to {@link #MAX_PER_TUTOR} of
 * them and students filter the listing by them. Each value is stored by name
 * in {@code tutor_categories} (the schema has a CHECK with this exact list).
 */
public enum TutorCategory {
    BUSINESS,
    INTERNATIONAL_EXAM,
    TRAVEL_TOURISM,
    MIGRATION,
    CITIZENSHIP,
    CONVERSATION,
    JOB_INTERVIEWS,
    TECH_IT,
    LEGAL,
    HEALTH,
    CUSTOMER_SERVICE,
    PUBLIC_SPEAKING_PRO,
    PUBLIC_SPEAKING_EVENTS,
    WRITING,
    ACADEMIC;

    /**
     * Most categories one tutor can carry. The single source of the limit: the
     * form, the service and the view all read this value.
     */
    public static final int MAX_PER_TUTOR = 5;
}
