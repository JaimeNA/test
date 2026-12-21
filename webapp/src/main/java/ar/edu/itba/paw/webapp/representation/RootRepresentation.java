package ar.edu.itba.paw.webapp.representation;

import java.net.URI;

import javax.ws.rs.core.UriBuilder;
import javax.ws.rs.core.UriInfo;

/**
 * The API root: the one URL the SPA knows beforehand. It links each collection, and gives a
 * template for each resource the client may only have an id of (entering a tutor's page directly).
 * Templates are strings, not URIs: their {@code {id}} is not a valid URI character.
 */
public class RootRepresentation {

    private URI self;
    private URI tutors;
    private String tutor;
    private URI users;
    private String user;
    private URI reservations;
    private String reservation;
    private URI recurringReservations;
    private String recurringReservation;
    private String favorite;
    private URI images;
    private String image;
    private URI certificates;
    private String certificate;
    private URI languages;
    private URI levels;
    private URI categories;
    private URI modalities;
    private URI timeBands;
    private URI neighborhoods;
    private String neighborhood;

    public RootRepresentation() {
        // For MOXy.
    }

    public static RootRepresentation of(final UriInfo uriInfo) {
        final RootRepresentation root = new RootRepresentation();
        // Without the base URI's trailing slash: the root is /api, which is what the access rules open.
        root.self = URI.create(uriInfo.getBaseUri().toString().replaceAll("/$", ""));
        root.tutors = collection(uriInfo, ApiPaths.TUTORS);
        root.tutor = template(uriInfo, ApiPaths.TUTORS, "{id}");
        root.users = collection(uriInfo, ApiPaths.USERS);
        root.user = template(uriInfo, ApiPaths.USERS, "{id}");
        root.reservations = collection(uriInfo, ApiPaths.RESERVATIONS);
        root.reservation = template(uriInfo, ApiPaths.RESERVATIONS, "{id}");
        root.recurringReservations = collection(uriInfo, ApiPaths.RECURRING_RESERVATIONS);
        root.recurringReservation = template(uriInfo, ApiPaths.RECURRING_RESERVATIONS, "{id}");
        root.favorite = template(uriInfo, ApiPaths.FAVORITES, "{studentId},{tutorId}");
        root.images = collection(uriInfo, ApiPaths.IMAGES);
        root.image = template(uriInfo, ApiPaths.IMAGES, "{id}");
        root.certificates = collection(uriInfo, ApiPaths.CERTIFICATES);
        root.certificate = template(uriInfo, ApiPaths.CERTIFICATES, "{id}");
        root.languages = collection(uriInfo, ApiPaths.LANGUAGES);
        root.levels = collection(uriInfo, ApiPaths.LEVELS);
        root.categories = collection(uriInfo, ApiPaths.CATEGORIES);
        root.modalities = collection(uriInfo, ApiPaths.MODALITIES);
        root.timeBands = collection(uriInfo, ApiPaths.TIME_BANDS);
        root.neighborhoods = collection(uriInfo, ApiPaths.NEIGHBORHOODS);
        root.neighborhood = template(uriInfo, ApiPaths.NEIGHBORHOODS, "{id}");
        return root;
    }

    private static URI collection(final UriInfo uriInfo, final String path) {
        return uriInfo.getBaseUriBuilder().path(path).build();
    }

    /** The collection's URI, then the template's own segment written as is. */
    private static String template(final UriInfo uriInfo, final String path, final String segment) {
        final String collection = UriBuilder.fromUri(collection(uriInfo, path)).toTemplate();
        return collection + "/" + segment;
    }

    public URI getSelf() { return self; }
    public void setSelf(final URI self) { this.self = self; }
    public URI getTutors() { return tutors; }
    public void setTutors(final URI tutors) { this.tutors = tutors; }
    public String getTutor() { return tutor; }
    public void setTutor(final String tutor) { this.tutor = tutor; }
    public URI getUsers() { return users; }
    public void setUsers(final URI users) { this.users = users; }
    public String getUser() { return user; }
    public void setUser(final String user) { this.user = user; }
    public URI getReservations() { return reservations; }
    public void setReservations(final URI reservations) { this.reservations = reservations; }
    public String getReservation() { return reservation; }
    public void setReservation(final String reservation) { this.reservation = reservation; }
    public URI getRecurringReservations() { return recurringReservations; }
    public void setRecurringReservations(final URI recurringReservations) { this.recurringReservations = recurringReservations; }
    public String getRecurringReservation() { return recurringReservation; }
    public void setRecurringReservation(final String recurringReservation) { this.recurringReservation = recurringReservation; }
    public String getFavorite() { return favorite; }
    public void setFavorite(final String favorite) { this.favorite = favorite; }
    public URI getImages() { return images; }
    public void setImages(final URI images) { this.images = images; }
    public String getImage() { return image; }
    public void setImage(final String image) { this.image = image; }
    public URI getCertificates() { return certificates; }
    public void setCertificates(final URI certificates) { this.certificates = certificates; }
    public String getCertificate() { return certificate; }
    public void setCertificate(final String certificate) { this.certificate = certificate; }
    public URI getLanguages() { return languages; }
    public void setLanguages(final URI languages) { this.languages = languages; }
    public URI getLevels() { return levels; }
    public void setLevels(final URI levels) { this.levels = levels; }
    public URI getCategories() { return categories; }
    public void setCategories(final URI categories) { this.categories = categories; }
    public URI getModalities() { return modalities; }
    public void setModalities(final URI modalities) { this.modalities = modalities; }
    public URI getTimeBands() { return timeBands; }
    public void setTimeBands(final URI timeBands) { this.timeBands = timeBands; }
    public URI getNeighborhoods() { return neighborhoods; }
    public void setNeighborhoods(final URI neighborhoods) { this.neighborhoods = neighborhoods; }
    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(final String neighborhood) { this.neighborhood = neighborhood; }
}
