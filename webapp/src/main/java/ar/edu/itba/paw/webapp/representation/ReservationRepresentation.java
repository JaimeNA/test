package ar.edu.itba.paw.webapp.representation;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import javax.ws.rs.core.EntityTag;
import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;

/**
 * A single class between a student and a tutor ({@link ApiMediaTypes#RESERVATION}). The instants
 * are ISO-8601 with offset; showing them on the user's clock is the SPA's job.
 */
public class ReservationRepresentation {

    private long id;
    private ReservationState state;
    /** ISO-8601 with offset, as Strings: MOXy has no mapping for java.time. */
    private String start;
    private String end;
    /** When an unanswered request expires; null unless it is pending. */
    private String expiresAt;
    private Language language;
    /** The hourly rate. */
    private BigDecimal price;
    private BigDecimal totalPrice;
    private String currency;
    private String classInfo;
    private URI self;
    private URI tutor;
    private URI student;

    public ReservationRepresentation() {
        // For MOXy.
    }

    public static ReservationRepresentation of(final UriInfo uriInfo, final Reservation reservation) {
        final ReservationRepresentation representation = new ReservationRepresentation();
        representation.id = reservation.getReservationId();
        representation.state = reservation.getState();
        representation.start = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(reservation.getTimeStart());
        representation.end = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(reservation.getTimeEnd());
        representation.expiresAt = reservation.getExpiresAt() == null ? null
                : DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(reservation.getExpiresAt());
        representation.language = reservation.getLanguage();
        representation.price = reservation.getPrice();
        representation.totalPrice = reservation.getTotalPrice();
        representation.currency = reservation.getCurrency();
        representation.classInfo = reservation.getClassInfo();
        representation.self = self(uriInfo, reservation);
        representation.tutor = TutorLinks.self(uriInfo, reservation.getTutor()).build();
        representation.student = uriInfo.getBaseUriBuilder().path(ApiPaths.USERS)
                .path(String.valueOf(reservation.getStudent().getUserId())).build();
        return representation;
    }

    public static URI self(final UriInfo uriInfo, final Reservation reservation) {
        return uriInfo.getBaseUriBuilder().path(ApiPaths.RESERVATIONS)
                .path(String.valueOf(reservation.getReservationId())).build();
    }

    /**
     * A strong tag over what changes after the class is booked: its state and its class info.
     * A digest, not {@code Objects.hash}: the hash of an enum changes with each JVM start, and
     * 32 bits can collide into a stale 304.
     */
    public EntityTag entityTag() {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((state.name() + '\0' + Objects.toString(classInfo, "")).getBytes(StandardCharsets.UTF_8));
            final StringBuilder hex = new StringBuilder();
            for (final byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return new EntityTag(hex.toString());
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every JVM implements SHA-256", e);
        }
    }

    public long getId() { return id; }
    public void setId(final long id) { this.id = id; }

    public ReservationState getState() { return state; }
    public void setState(final ReservationState state) { this.state = state; }

    public String getStart() { return start; }
    public void setStart(final String start) { this.start = start; }

    public String getEnd() { return end; }
    public void setEnd(final String end) { this.end = end; }

    public String getExpiresAt() { return expiresAt; }
    public void setExpiresAt(final String expiresAt) { this.expiresAt = expiresAt; }

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(final BigDecimal price) { this.price = price; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(final BigDecimal totalPrice) { this.totalPrice = totalPrice; }

    public String getCurrency() { return currency; }
    public void setCurrency(final String currency) { this.currency = currency; }

    public String getClassInfo() { return classInfo; }
    public void setClassInfo(final String classInfo) { this.classInfo = classInfo; }

    public URI getSelf() { return self; }
    public void setSelf(final URI self) { this.self = self; }

    public URI getTutor() { return tutor; }
    public void setTutor(final URI tutor) { this.tutor = tutor; }

    public URI getStudent() { return student; }
    public void setStudent(final URI student) { this.student = student; }
}
