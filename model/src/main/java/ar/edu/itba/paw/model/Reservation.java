package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;

public class Reservation {

    private static final long MINUTES_PER_HOUR = 60;

    private final Long reservationId;
    private final Long tutorId;
    private final Long studentId;
    private final Language language;
    private final Long availabilityId;
    private final OffsetDateTime timeStart;
    private final OffsetDateTime timeEnd;
    private final ReservationState state;
    private final BigDecimal price;
    private final String currency;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime cancelledAt;

    public Reservation(
            Long reservationId,
            Long tutorId,
            Long studentId,
            Language language,
            Long availabilityId,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            ReservationState state,
            BigDecimal price,
            String currency,
            OffsetDateTime createdAt,
            OffsetDateTime cancelledAt
    ) {
        this.reservationId = reservationId;
        this.tutorId = tutorId;
        this.studentId = studentId;
        this.language = language;
        this.availabilityId = availabilityId;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.state = state;
        this.price = price;
        this.currency = currency;
        this.createdAt = createdAt;
        this.cancelledAt = cancelledAt;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public Language getLanguage() {
        return language;
    }

    public Long getAvailabilityId() {
        return availabilityId;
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

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getCancelledAt() {
        return cancelledAt;
    }
}
