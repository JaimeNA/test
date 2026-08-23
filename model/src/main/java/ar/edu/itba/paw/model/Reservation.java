package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Reservation {

    private Long reservationId;
    private Long tutorId;
    private Long studentId;
    private String languageCode;
    private Long availabilityId;
    private OffsetDateTime timeStart;
    private OffsetDateTime timeEnd;
    private String state;
    private BigDecimal price;
    private String currency;
    private OffsetDateTime createdAt;
    private OffsetDateTime cancelledAt;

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
            String currency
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
    }

    public Long getReservationId() {
        return reservationId;
    }

    public void setReservationId(Long reservationId) {
        this.reservationId = reservationId;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public void setTutorId(Long tutorId) {
        this.tutorId = tutorId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public Long getAvailabilityId() {
        return availabilityId;
    }

    public void setAvailabilityId(Long availabilityId) {
        this.availabilityId = availabilityId;
    }

    public OffsetDateTime getTimeStart() {
        return timeStart;
    }

    public void setTimeStart(OffsetDateTime timeStart) {
        this.timeStart = timeStart;
    }

    public OffsetDateTime getTimeEnd() {
        return timeEnd;
    }

    public void setTimeEnd(OffsetDateTime timeEnd) {
        this.timeEnd = timeEnd;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(OffsetDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
