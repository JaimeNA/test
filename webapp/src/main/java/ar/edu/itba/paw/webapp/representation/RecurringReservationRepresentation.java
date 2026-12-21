package ar.edu.itba.paw.webapp.representation;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Objects;

import javax.ws.rs.core.EntityTag;
import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;

/**
 * A weekly class between a student and a tutor ({@link ApiMediaTypes#RECURRING_RESERVATION}): the
 * span of its first class, repeated every week from then on at the same instant. The instants are
 * ISO-8601 in UTC; showing them on the user's clock is the SPA's job.
 */
public class RecurringReservationRepresentation {

    private long id;
    private ReservationState state;
    private String firstStart;
    private String firstEnd;
    private Language language;
    /** The hourly rate. */
    private BigDecimal price;
    /** What each class costs. */
    private BigDecimal totalPrice;
    private String currency;
    private String classInfo;
    private URI self;
    private URI tutor;
    private URI student;

    public RecurringReservationRepresentation() {
        // For MOXy.
    }

    public static RecurringReservationRepresentation of(final UriInfo uriInfo, final RecurringReservation series) {
        final RecurringReservationRepresentation representation = new RecurringReservationRepresentation();
        representation.id = series.getRecurringReservationId();
        representation.state = series.getState();
        representation.firstStart = Representations.instant(series.getFirstClassStartInstant());
        representation.firstEnd = Representations.instant(series.getFirstClassEndInstant());
        representation.language = series.getLanguage();
        representation.price = series.getPrice();
        representation.totalPrice = series.getTotalPrice();
        representation.currency = series.getCurrency();
        representation.classInfo = series.getClassInfo();
        representation.self = self(uriInfo, series);
        representation.tutor = TutorLinks.self(uriInfo, series.getTutor()).build();
        representation.student = uriInfo.getBaseUriBuilder().path(ApiPaths.USERS)
                .path(String.valueOf(series.getStudent().getUserId())).build();
        return representation;
    }

    public static URI self(final UriInfo uriInfo, final RecurringReservation series) {
        return uriInfo.getBaseUriBuilder().path(ApiPaths.RECURRING_RESERVATIONS)
                .path(String.valueOf(series.getRecurringReservationId())).build();
    }

    /** A strong tag over what changes after the series is booked: its state and its class info. */
    public EntityTag entityTag() {
        return Representations.strongTag(state.name(), Objects.toString(classInfo, ""));
    }

    public long getId() { return id; }
    public void setId(final long id) { this.id = id; }

    public ReservationState getState() { return state; }
    public void setState(final ReservationState state) { this.state = state; }

    public String getFirstStart() { return firstStart; }
    public void setFirstStart(final String firstStart) { this.firstStart = firstStart; }

    public String getFirstEnd() { return firstEnd; }
    public void setFirstEnd(final String firstEnd) { this.firstEnd = firstEnd; }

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
