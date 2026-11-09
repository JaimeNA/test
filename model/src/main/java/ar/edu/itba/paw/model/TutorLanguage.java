package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import ar.edu.itba.paw.model.converter.LanguageCodeConverter;

/**
 * A language a tutor teaches, with its range of levels and its rate. It
 * belongs to its {@link Tutor}, which creates, updates and removes it (see
 * {@link Tutor#offerLanguages}).
 */
@Entity
@Table(name = "tutor_languages")
public class TutorLanguage {

    /** The only currency supported for now; tutor sign-up does not ask for it. */
    public static final String DEFAULT_CURRENCY = "ARS";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tutor_language_id")
    private long id;

    @Column(name = "tutor_id", nullable = false)
    private long tutorId;

    @Convert(converter = LanguageCodeConverter.class)
    @Column(name = "language_code", length = 8, nullable = false)
    private Language language;

    @Enumerated(EnumType.STRING)
    @Column(name = "min_level", length = 2, nullable = false)
    private ProficiencyLevel minLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "max_level", length = 2, nullable = false)
    private ProficiencyLevel maxLevel;

    @Column(name = "hourly_rate", precision = 10, scale = 2, nullable = false)
    private BigDecimal hourlyRate;

    @Column(length = 3, nullable = false)
    private String currency;

    /** The id only: the bytes live in {@code certificates} and no tutor query loads them. */
    @Column(name = "certificate_id")
    private Long certificateId;

    /** Nobody verifies certificates yet: every one stays unverified for now. */
    @Column(name = "certificate_verified", nullable = false)
    private boolean certificateVerified;

    protected TutorLanguage() {
        // For Hibernate.
    }

    public TutorLanguage(final long id, final long tutorId, final Language language,
                         final ProficiencyLevel minLevel, final ProficiencyLevel maxLevel,
                         final BigDecimal hourlyRate, final String currency) {
        this.id = id;
        this.tutorId = tutorId;
        this.language = language;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.hourlyRate = hourlyRate;
        this.currency = currency;
    }

    public TutorLanguage(final long id, final long tutorId, final Language language,
                         final ProficiencyLevel minLevel, final ProficiencyLevel maxLevel,
                         final BigDecimal hourlyRate, final String currency,
                         final Long certificateId, final boolean certificateVerified) {
        this(id, tutorId, language, minLevel, maxLevel, hourlyRate, currency);
        this.certificateId = certificateId;
        this.certificateVerified = certificateVerified;
    }

    /** A language the tutor starts offering, before it is stored. */
    TutorLanguage(final long tutorId, final LanguageOffer offer, final BigDecimal hourlyRate, final String currency) {
        this.tutorId = tutorId;
        this.language = offer.getLanguage();
        update(offer, hourlyRate, currency);
    }

    public long getId() { return id; }
    public long getTutorId() { return tutorId; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public ProficiencyLevel getMaxLevel() { return maxLevel; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public String getCurrency() { return currency; }
    public Long getCertificateId() { return certificateId; }
    public boolean isCertificateVerified() { return certificateVerified; }

    public boolean hasCertificate() {
        return certificateId != null;
    }

    /** For {@code TutorDao}: a new file is unverified until someone reviews it. */
    public void replaceCertificate(final long certificateId) {
        this.certificateId = certificateId;
        this.certificateVerified = false;
    }

    /** For {@code TutorDao}: the language stays, without a certificate. */
    public void removeCertificate() {
        this.certificateId = null;
        this.certificateVerified = false;
    }

    /**
     * For its {@link Tutor}: the same language, offered on new terms. The
     * certificate stays; if the top level changes it is no longer verified,
     * since it backed the previous one.
     */
    void update(final LanguageOffer offer, final BigDecimal hourlyRate, final String currency) {
        if (offer.getMaxLevel() != maxLevel) {
            this.certificateVerified = false;
        }
        this.minLevel = offer.getMinLevel();
        this.maxLevel = offer.getMaxLevel();
        this.hourlyRate = hourlyRate;
        this.currency = currency;
    }

    /** For the admin review: the certificate on file backs the stated levels. */
    public void verifyCertificate() {
        if (!hasCertificate()) {
            throw new IllegalStateException("Language " + id + " has no certificate to verify");
        }
        this.certificateVerified = true;
    }

    /** For the admin review: the certificate on file is rejected. */
    public void unverifyCertificate() {
        this.certificateVerified = false;
    }
    
    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TutorLanguage)) return false;
        return getId() == ((TutorLanguage) o).getId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "TutorLanguage{id=" + id + ", tutorId=" + tutorId + ", language=" + language + "}";
    }
}
