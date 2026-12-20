package ar.edu.itba.paw.webapp.representation;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;

/**
 * A tutor as a listing card shows it ({@link ApiMediaTypes#TUTOR_SUMMARY}):
 * what the search, the favorites and the assistant need, and the link to
 * the full profile. Everything here comes in the search's own queries, so a
 * page of summaries adds no query per tutor.
 */
public class TutorSummaryRepresentation {

    private long id;
    private String name;
    private List<ApiModality> modalities;
    private NeighborhoodRepresentation neighborhood;
    private List<TutorLanguageRepresentation> languages;
    private BigDecimal hourlyRate;
    private RatingRepresentation rating;
    private Integer affinity;
    private URI self;
    private URI image;

    public TutorSummaryRepresentation() {
        // For MOXy.
    }

    public static TutorSummaryRepresentation of(final UriInfo uriInfo, final TutorMatchDTO match) {
        final Tutor tutor = match.getTutor();
        final TutorSummaryRepresentation representation = new TutorSummaryRepresentation();
        representation.id = tutor.getId();
        representation.name = tutor.getUser().getName();
        representation.modalities = ApiModality.listOf(tutor.getModalities());
        representation.neighborhood = tutor.getNeighborhood() == null ? null
                : NeighborhoodRepresentation.of(uriInfo, tutor.getNeighborhood());
        representation.languages = tutor.getLanguages().stream()
                .map(offer -> TutorLanguageRepresentation.of(uriInfo, offer))
                .collect(Collectors.toList());
        representation.hourlyRate = tutor.getHourlyRate();
        representation.rating = RatingRepresentation.of(match.getRating());
        representation.affinity = match.getAffinityPercent();
        representation.self = TutorLinks.self(uriInfo, tutor).build();
        representation.image = TutorLinks.image(uriInfo, tutor);
        return representation;
    }

    public long getId() { return id; }
    public void setId(final long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(final String name) { this.name = name; }

    public List<ApiModality> getModalities() { return modalities; }
    public void setModalities(final List<ApiModality> modalities) { this.modalities = modalities; }

    public NeighborhoodRepresentation getNeighborhood() { return neighborhood; }
    public void setNeighborhood(final NeighborhoodRepresentation neighborhood) { this.neighborhood = neighborhood; }

    public List<TutorLanguageRepresentation> getLanguages() { return languages; }
    public void setLanguages(final List<TutorLanguageRepresentation> languages) { this.languages = languages; }

    /** The cheapest hour the tutor offers, which the card shows. */
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public RatingRepresentation getRating() { return rating; }
    public void setRating(final RatingRepresentation rating) { this.rating = rating; }

    /** From 0 to 100 when the listing is sorted by affinity; absent otherwise. */
    public Integer getAffinity() { return affinity; }
    public void setAffinity(final Integer affinity) { this.affinity = affinity; }

    public URI getSelf() { return self; }
    public void setSelf(final URI self) { this.self = self; }

    public URI getImage() { return image; }
    public void setImage(final URI image) { this.image = image; }
}
