package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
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

import ar.edu.itba.paw.model.converter.LanguageCodeConverter;

@Entity
@Table(name = "recurring_reservations")
public class RecurringReservation {

    private static final long MINUTES_PER_HOUR = 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recurring_reservation_id")
    private Long recurringReservationId;

    @Column(name = "tutor_id", nullable = false)
    private long tutorId;

    @Column(name = "student_id", nullable = false)
    private long studentId;

    @Convert(converter = LanguageCodeConverter.class)
    @Column(name = "language_code", length = 8, nullable = false)
    private Language language;

    @Column(nullable = false)
    private short weekday;

    @Column(name = "time_start", nullable = false)
    private LocalTime timeStart;

    @Column(name = "time_end", nullable = false)
    private LocalTime timeEnd;

    @Column(name = "first_class_date", nullable = false)
    private LocalDate firstClassDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", length = 20, nullable = false)
    private ReservationState state;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(length = 3, nullable = false)
    private String currency;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    @Column(name = "cancelled_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime cancelledAt;

    protected RecurringReservation() {
        // For Hibernate.
    }

    public RecurringReservation(
            final Long recurringReservationId,
            final long tutorId,
            final long studentId,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final ReservationState state,
            final BigDecimal price,
            final String currency,
            final OffsetDateTime createdAt,
            final OffsetDateTime cancelledAt
    ) {
        this.recurringReservationId = recurringReservationId;
        this.tutorId = tutorId;
        this.studentId = studentId;
        this.language = language;
        this.weekday = weekday;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.firstClassDate = firstClassDate;
        this.state = state;
        this.price = price;
        this.currency = currency;
        this.createdAt = createdAt;
        this.cancelledAt = cancelledAt;
    }

    /** A new recurring reservation, before it is stored: PENDING, created now, never cancelled yet. */
    public RecurringReservation(
            final long tutorId,
            final long studentId,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final BigDecimal price,
            final String currency
    ) {
        this(null, tutorId, studentId, language, weekday, timeStart, timeEnd, firstClassDate,
                ReservationState.PENDING, price, currency, OffsetDateTime.now(), null);
    }

    public Long getRecurringReservationId() {
        return recurringReservationId;
    }

    public long getTutorId() {
        return tutorId;
    }

    public long getStudentId() {
        return studentId;
    }

    public Language getLanguage() {
        return language;
    }

    public short getWeekday() {
        return weekday;
    }

    public LocalTime getTimeStart() {
        return timeStart;
    }

    public LocalTime getTimeEnd() {
        return timeEnd;
    }

    public String getFormattedTimeStart() {
        return String.format("%02d:%02d", timeStart.getHour(), timeStart.getMinute());
    }

    public String getFormattedTimeEnd() {
        return timeEnd.getSecond() > 0 ? "24:00" : String.format("%02d:%02d", timeEnd.getHour(), timeEnd.getMinute());
    }

    public LocalDate getFirstClassDate() {
        return firstClassDate;
    }

    public ReservationState getState() {
        return state;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getHours() {
        final long minutes = Duration.between(timeStart, timeEnd).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(MINUTES_PER_HOUR), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalPrice() {
        return price.multiply(getHours()).setScale(2, RoundingMode.HALF_UP);
    }

    public String getCurrency() {
        return currency;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getCancelledAt() {
        return cancelledAt;
    }

    public WeeklyTimeRange toWeeklyTimeRange() {
        return new WeeklyTimeRange(weekday, timeStart, timeEnd);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof RecurringReservation)) return false;
        return Objects.equals(getRecurringReservationId(), ((RecurringReservation) o).getRecurringReservationId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getRecurringReservationId());
    }

    @Override
    public String toString() {
        return "RecurringReservation{id=" + recurringReservationId + ", tutorId=" + tutorId
                + ", studentId=" + studentId + ", weekday=" + weekday + ", " + timeStart + "-" + timeEnd
                + ", state=" + state + "}";
    }
}
