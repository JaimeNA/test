package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Reservation {

    private final Long reservationId;
    private final Long tutorId;
    private final Long studentId;
    private final String languageCode;
    private final Long availabilityId;
    private final OffsetDateTime timeStart;
    private final OffsetDateTime timeEnd;
    private final String state;
    private final BigDecimal price;
    private final String currency;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime cancelledAt;

    public Reservation(
            Long reservationId,
            Long tutorId,
            Long studentId,
            String languageCode,
            Long availabilityId,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            String state,
            BigDecimal price,
            String currency,
            OffsetDateTime createdAt,
            OffsetDateTime cancelledAt
    ) {
        this.reservationId = reservationId;
        this.tutorId = tutorId;
        this.studentId = studentId;
        this.languageCode = languageCode;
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

    public String getLanguageCode() {
        return languageCode;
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

    public String getState() {
        return state;
    }

    public BigDecimal getPrice() {
        return price;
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
