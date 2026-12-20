package ar.edu.itba.paw.webapp.representation;

import java.net.URI;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;

/**
 * A tutor's full profile ({@link ApiMediaTypes#TUTOR}): its page, and what the
 * tutor edits. The agenda is the weekly one, in the tutor's own timezone;
 * the bookable times, the reviews and the certificates are resources of
 * their own, linked from here.
 */
public class TutorRepresentation {

    private long id;
    private String name;
    private String headline;
    private String presentation;
    private boolean published;
    private short minutesPerClass;
    private int minAdvanceDays;
    private int maxAdvanceDays;
    private List<ApiModality> modalities;
    private List<TutorCategory> categories;
    private NeighborhoodRepresentation neighborhood;
    private String timezone;
    /** ISO-8601 with offset: MOXy has no mapping for java.time. */
    private String createdAt;
    private List<TutorLanguageRepresentation> languages;
    private List<AvailabilityRepresentation> availability;
    private RatingRepresentation rating;
    private URI self;
    private URI image;
    private URI slots;
    private URI reviews;
    private URI certificates;

    public TutorRepresentation() {
        // For MOXy.
    }

    /** The availability and the rating are not stored with the profile: the caller reads them apart. */
    public static TutorRepresentation of(final UriInfo uriInfo, final Tutor tutor,
                                         final List<WeeklyTimeRange> availability, final RatingSummaryDTO rating) {
        final TutorRepresentation representation = new TutorRepresentation();
        representation.id = tutor.getId();
        representation.name = tutor.getUser().getName();
        representation.headline = tutor.getHeadline();
        representation.presentation = tutor.getPresentation();
        representation.published = tutor.isPublished();
        representation.minutesPerClass = tutor.getMinutesPerClass();
        representation.minAdvanceDays = tutor.getMinAdvanceDays();
        representation.maxAdvanceDays = tutor.getMaxAdvanceDays();
        representation.modalities = ApiModality.listOf(tutor.getModalities());
        representation.categories = new ArrayList<>(tutor.getCategories());
        representation.neighborhood = tutor.getNeighborhood() == null ? null
                : NeighborhoodRepresentation.of(uriInfo, tutor.getNeighborhood());
        representation.timezone = tutor.getTimezone().getId();
        representation.createdAt = tutor.getCreatedAt() == null ? null
                : DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(tutor.getCreatedAt());
        representation.languages = tutor.getLanguages().stream()
                .map(offer -> TutorLanguageRepresentation.of(uriInfo, offer))
                .collect(Collectors.toList());
        representation.availability = availability.stream()
                .map(AvailabilityRepresentation::of)
                .collect(Collectors.toList());
        representation.rating = RatingRepresentation.of(rating);
        representation.self = TutorLinks.self(uriInfo, tutor).build();
        representation.image = TutorLinks.image(uriInfo, tutor);
        representation.slots = TutorLinks.self(uriInfo, tutor).path(ApiPaths.SLOTS).build();
        representation.reviews = byTutor(uriInfo, ApiPaths.REVIEWS, tutor);
        representation.certificates = byTutor(uriInfo, ApiPaths.CERTIFICATES, tutor);
        return representation;
    }

    /** A collection filtered by this tutor: {@code /reviews?tutor={id}}. */
    private static URI byTutor(final UriInfo uriInfo, final String collection, final Tutor tutor) {
        return uriInfo.getBaseUriBuilder()
                .path(collection)
                .queryParam(ApiPaths.TUTOR_FILTER, tutor.getId())
                .build();
    }

    public long getId() { return id; }
    public void setId(final long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(final String name) { this.name = name; }

    public String getHeadline() { return headline; }
    public void setHeadline(final String headline) { this.headline = headline; }

    public String getPresentation() { return presentation; }
    public void setPresentation(final String presentation) { this.presentation = presentation; }

    public boolean isPublished() { return published; }
    public void setPublished(final boolean published) { this.published = published; }

    public short getMinutesPerClass() { return minutesPerClass; }
    public void setMinutesPerClass(final short minutesPerClass) { this.minutesPerClass = minutesPerClass; }

    public int getMinAdvanceDays() { return minAdvanceDays; }
    public void setMinAdvanceDays(final int minAdvanceDays) { this.minAdvanceDays = minAdvanceDays; }

    public int getMaxAdvanceDays() { return maxAdvanceDays; }
    public void setMaxAdvanceDays(final int maxAdvanceDays) { this.maxAdvanceDays = maxAdvanceDays; }

    public List<ApiModality> getModalities() { return modalities; }
    public void setModalities(final List<ApiModality> modalities) { this.modalities = modalities; }

    public List<TutorCategory> getCategories() { return categories; }
    public void setCategories(final List<TutorCategory> categories) { this.categories = categories; }

    public NeighborhoodRepresentation getNeighborhood() { return neighborhood; }
    public void setNeighborhood(final NeighborhoodRepresentation neighborhood) { this.neighborhood = neighborhood; }

    /** The IANA id of the zone the agenda is written in. */
    public String getTimezone() { return timezone; }
    public void setTimezone(final String timezone) { this.timezone = timezone; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(final String createdAt) { this.createdAt = createdAt; }

    public List<TutorLanguageRepresentation> getLanguages() { return languages; }
    public void setLanguages(final List<TutorLanguageRepresentation> languages) { this.languages = languages; }

    public List<AvailabilityRepresentation> getAvailability() { return availability; }
    public void setAvailability(final List<AvailabilityRepresentation> availability) { this.availability = availability; }

    public RatingRepresentation getRating() { return rating; }
    public void setRating(final RatingRepresentation rating) { this.rating = rating; }

    public URI getSelf() { return self; }
    public void setSelf(final URI self) { this.self = self; }

    public URI getImage() { return image; }
    public void setImage(final URI image) { this.image = image; }

    public URI getSlots() { return slots; }
    public void setSlots(final URI slots) { this.slots = slots; }

    public URI getReviews() { return reviews; }
    public void setReviews(final URI reviews) { this.reviews = reviews; }

    public URI getCertificates() { return certificates; }
    public void setCertificates(final URI certificates) { this.certificates = certificates; }
}
