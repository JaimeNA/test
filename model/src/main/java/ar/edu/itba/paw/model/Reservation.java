package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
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
import javax.persistence.JoinColumn;
import javax.persistence.FetchType;
import javax.persistence.ManyToOne;

import ar.edu.itba.paw.model.converter.LanguageCodeConverter;

@Entity
@Table(name = "reservations")
public class Reservation {

    /** How long an unanswered PENDING request may sit before it is auto-expired. */
    public static final int PENDING_EXPIRATION_HOURS = 48;

    /** The longest a single reservation may last. */
    public static final int MAX_DURATION_HOURS = 3;

    /** Maximum character length for the tutor-editable class information (address or meeting link). */
    public static final int CLASS_INFO_MAX_LENGTH = 200;

    private static final long MINUTES_PER_HOUR = 60;

    /** True when a span lasts longer than {@link #MAX_DURATION_HOURS}. */
    public static boolean exceedsMaxDuration(final OffsetDateTime start, final OffsetDateTime end) {
        return Duration.between(start, end).compareTo(Duration.ofHours(MAX_DURATION_HOURS)) > 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private long reservationId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tutor_id", nullable = false)
    private Tutor tutor;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Convert(converter = LanguageCodeConverter.class)
    @Column(name = "language_code", length = 8, nullable = false)
    private Language language;

    @Column(name = "time_start", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime timeStart;

    @Column(name = "time_end", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime timeEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", length = 20, nullable = false)
    private ReservationState state;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(length = 3, nullable = false)
    private String currency;

    @Column(name = "class_info", length = CLASS_INFO_MAX_LENGTH)
    private String classInfo;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    protected Reservation() {
        // For Hibernate. We love you!
    }
    
    /** Detached copy, e.g. to keep using the data after the original is deleted. Never persist it. */
    public Reservation(final Reservation other) {
        this(other.getReservationId(),
                other.getTutor(),
                other.getStudent(),
                other.getLanguage(),
                other.getTimeStart(),
                other.getTimeEnd(),
                other.getState(),
                other.getPrice(),
                other.getCurrency(),
                other.getClassInfo(),
                other.getCreatedAt());
    }

    public Reservation(
            long reservationId,
            Tutor tutor,
            User student,
            Language language,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            ReservationState state,
            BigDecimal price,
            String currency,
            OffsetDateTime createdAt
    ) {
        this(reservationId, tutor, student, language, timeStart, timeEnd, state, price, currency, null, createdAt);
    }

    public Reservation(
            long reservationId,
            Tutor tutor,
            User student,
            Language language,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            ReservationState state,
            BigDecimal price,
            String currency,
            String classInfo,
            OffsetDateTime createdAt
    ) {
        this.reservationId = reservationId;
        this.tutor = tutor;
        this.student = student;
        this.language = language;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.state = state;
        this.price = price;
        this.currency = currency;
        this.classInfo = classInfo;
        this.createdAt = createdAt;
    }

    /** A new reservation, before it is stored: PENDING, created now. */
    public Reservation(
            final Tutor tutor,
            final User student,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd,
            final BigDecimal price,
            final String currency
    ) {
        this(0, tutor, student, language, timeStart, timeEnd,
                ReservationState.PENDING, price, currency, OffsetDateTime.now());
    }

    public long getReservationId() {
        return reservationId;
    }

    public Tutor getTutor() {
        return tutor;
    }

    public User getStudent() {
        return student;
    }

    public Language getLanguage() {
        return language;
    }

    public OffsetDateTime getTimeStart() {
        return timeStart;
    }

    public OffsetDateTime getTimeEnd() {
        return timeEnd;
    }

    public ReservationState getState() {
        return state;
    }

    /** The hourly rate the tutor offered for this language when the class was booked. */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * How long the class lasts, in hours. The agenda is marked in half-hour
     * blocks, so the span is measured in minutes and scaled back to hours
     * (1.5, not 1) instead of counting whole hours.
     */
    public BigDecimal getHours() {
        final long minutes = Duration.between(timeStart, timeEnd).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(MINUTES_PER_HOUR), 2, RoundingMode.HALF_UP);
    }

    /** What the class costs: the hourly rate times the hours booked. */
    public BigDecimal getTotalPrice() {
        return price.multiply(getHours()).setScale(2, RoundingMode.HALF_UP);
    }

    public String getCurrency() {
        return currency;
    }

    public String getClassInfo() {
        return classInfo;
    }

    public void updateClassInfo(final String classInfo) {
        this.classInfo = classInfo;
    }

    /** When an unanswered request expires; null once it is confirmed. */
    public OffsetDateTime getExpiresAt() {
        return state == ReservationState.PENDING ? createdAt.plusHours(PENDING_EXPIRATION_HOURS) : null;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Reservation)) return false;
        return getReservationId() == ((Reservation) o).getReservationId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getReservationId());
    }
}
