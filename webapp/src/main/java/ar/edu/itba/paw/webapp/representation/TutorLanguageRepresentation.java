package ar.edu.itba.paw.webapp.representation;

import java.math.BigDecimal;
import java.net.URI;

import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TutorLanguage;

/**
 * A language the tutor teaches: the levels it covers and its price per hour.
 * The certificate, when the tutor uploaded one, is a link: the file itself is
 * served (and protected) by its own resource.
 */
public class TutorLanguageRepresentation {

    private Language language;
    private ProficiencyLevel minLevel;
    private ProficiencyLevel maxLevel;
    private BigDecimal hourlyRate;
    private String currency;
    private URI certificate;
    private boolean certificateVerified;

    public TutorLanguageRepresentation() {
        // For MOXy.
    }

    public static TutorLanguageRepresentation of(final UriInfo uriInfo, final TutorLanguage offer) {
        final TutorLanguageRepresentation representation = new TutorLanguageRepresentation();
        representation.language = offer.getLanguage();
        representation.minLevel = offer.getMinLevel();
        representation.maxLevel = offer.getMaxLevel();
        representation.hourlyRate = offer.getHourlyRate();
        representation.currency = offer.getCurrency();
        if (offer.hasCertificate()) {
            representation.certificate = uriInfo.getBaseUriBuilder()
                    .path(ApiPaths.CERTIFICATES)
                    .path(String.valueOf(offer.getCertificateId()))
                    .build();
            representation.certificateVerified = offer.isCertificateVerified();
        }
        return representation;
    }

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public ProficiencyLevel getMinLevel() { return minLevel; }
    public void setMinLevel(final ProficiencyLevel minLevel) { this.minLevel = minLevel; }

    public ProficiencyLevel getMaxLevel() { return maxLevel; }
    public void setMaxLevel(final ProficiencyLevel maxLevel) { this.maxLevel = maxLevel; }

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public String getCurrency() { return currency; }
    public void setCurrency(final String currency) { this.currency = currency; }

    public URI getCertificate() { return certificate; }
    public void setCertificate(final URI certificate) { this.certificate = certificate; }

    public boolean isCertificateVerified() { return certificateVerified; }
    public void setCertificateVerified(final boolean certificateVerified) { this.certificateVerified = certificateVerified; }
}
