package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", nullable = false)
    private Tutor tutor;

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

    /** Lazy: the bytes live in {@code certificates} and tutor queries never load them. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "certificate_id")
    private Certificate certificate;

    /** Nobody verifies certificates yet: every one stays unverified for now. */
    @Column(name = "certificate_verified", nullable = false)
    private boolean certificateVerified;

    protected TutorLanguage() {
        // For Hibernate.
    }

    public TutorLanguage(final long id, final Tutor tutor, final Language language,
                         final ProficiencyLevel minLevel, final ProficiencyLevel maxLevel,
                         final BigDecimal hourlyRate, final String currency) {
        this.id = id;
        this.tutor = tutor;
        this.language = language;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.hourlyRate = hourlyRate;
        this.currency = currency;
    }

    public TutorLanguage(final long id, final Tutor tutor, final Language language,
                         final ProficiencyLevel minLevel, final ProficiencyLevel maxLevel,
                         final BigDecimal hourlyRate, final String currency,
                         final Certificate certificate, final boolean certificateVerified) {
        this(id, tutor, language, minLevel, maxLevel, hourlyRate, currency);
        this.certificate = certificate;
        this.certificateVerified = certificateVerified;
    }

    /** A language the tutor starts offering, before it is stored. */
    TutorLanguage(final Tutor tutor, final LanguageOffer offer, final BigDecimal hourlyRate, final String currency) {
        this.tutor = tutor;
        this.language = offer.getLanguage();
        update(offer, hourlyRate, currency);
    }

    public long getId() { return id; }
    public Tutor getTutor() { return tutor; }
    public long getTutorId() { return tutor == null ? 0L : tutor.getId(); }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public ProficiencyLevel getMaxLevel() { return maxLevel; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public String getCurrency() { return currency; }
    public Certificate getCertificate() { return certificate; }
    /** Reads the proxy id without loading certificate bytes. */
    public Long getCertificateId() { return certificate == null ? null : certificate.getCertificateId(); }
    public boolean isCertificateVerified() { return certificateVerified; }

    public boolean hasCertificate() {
        return certificate != null;
    }

    /** For {@code TutorDao}: a new file is unverified until someone reviews it. */
    public void replaceCertificate(final Certificate certificate) {
        this.certificate = certificate;
        this.certificateVerified = false;
    }

    /** For {@code TutorDao}: the language stays, without a certificate. */
    public void removeCertificate() {
        this.certificate = null;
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
        this.certificateVerified = true;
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
        return "TutorLanguage{id=" + id + ", tutorId=" + getTutorId() + ", language=" + language + "}";
    }
}
