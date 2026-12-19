package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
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
@Table(name = "recurring_reservations")
public class RecurringReservation {

    private static final long MINUTES_PER_HOUR = 60;

    /** Maximum character length for the tutor-editable class information (address or meeting link). */
    public static final int CLASS_INFO_MAX_LENGTH = Reservation.CLASS_INFO_MAX_LENGTH;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recurring_reservation_id")
    private long recurringReservationId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tutor_id", nullable = false)
    private Tutor tutor;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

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

    @Column(name = "class_info", length = CLASS_INFO_MAX_LENGTH)
    private String classInfo;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    protected RecurringReservation() {
        // For Hibernate. We love you!
    }

    public RecurringReservation(
            final long recurringReservationId,
            final Tutor tutor,
            final User student,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final ReservationState state,
            final BigDecimal price,
            final String currency,
            final OffsetDateTime createdAt
    ) {
        this(recurringReservationId, tutor, student, language, weekday, timeStart, timeEnd, firstClassDate, state, price, currency, null, createdAt);
    }

    public RecurringReservation(
            final long recurringReservationId,
            final Tutor tutor,
            final User student,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final ReservationState state,
            final BigDecimal price,
            final String currency,
            final String classInfo,
            final OffsetDateTime createdAt
    ) {
        this.recurringReservationId = recurringReservationId;
        this.tutor = tutor;
        this.student = student;
        this.language = language;
        this.weekday = weekday;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.firstClassDate = firstClassDate;
        this.state = state;
        this.price = price;
        this.currency = currency;
        this.classInfo = classInfo;
        this.createdAt = createdAt;
    }

    /** Detached copy, e.g. to keep using the data after the original is deleted. Never persist it. */
    public RecurringReservation(final RecurringReservation other) {
        this(other.getRecurringReservationId(),
                other.getTutor(),
                other.getStudent(),
                other.getLanguage(),
                other.getWeekday(),
                other.getTimeStart(),
                other.getTimeEnd(),
                other.getFirstClassDate(),
                other.getState(),
                other.getPrice(),
                other.getCurrency(),
                other.getClassInfo(),
                other.getCreatedAt());
    }
    
    /** A new recurring reservation, before it is stored: PENDING, created now. */
    public RecurringReservation(
            final Tutor tutor,
            final User student,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final BigDecimal price,
            final String currency
    ) {
        this(0, tutor, student, language, weekday, timeStart, timeEnd, firstClassDate,
                ReservationState.PENDING, price, currency, OffsetDateTime.now());
    }

    public long getRecurringReservationId() {
        return recurringReservationId;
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
        return WeeklyTimeRange.isEndOfDay(timeEnd) ? "24:00" : String.format("%02d:%02d", timeEnd.getHour(), timeEnd.getMinute());
    }

    public LocalDate getFirstClassDate() {
        return firstClassDate;
    }

    public OffsetDateTime getFirstClassStartInstant() {
        return firstClassDate.atTime(timeStart).atOffset(ZoneOffset.UTC);
    }

    public OffsetDateTime getFirstClassEndInstant() {
        return toWeeklyTimeRange().endOn(firstClassDate, ZoneOffset.UTC);
    }

    public short getWeekday(final ZoneId zone) {
        return (short) (getFirstClassStartInstant().atZoneSameInstant(zone).getDayOfWeek().getValue() - 1);
    }

    public LocalTime getTimeStart(final ZoneId zone) {
        return getFirstClassStartInstant().atZoneSameInstant(zone).toLocalTime();
    }

    public LocalTime getTimeEnd(final ZoneId zone) {
        return getFirstClassEndInstant().atZoneSameInstant(zone).toLocalTime();
    }

    public LocalDate getFirstClassDate(final ZoneId zone) {
        return getFirstClassStartInstant().atZoneSameInstant(zone).toLocalDate();
    }

    public String getFormattedTimeStart(final ZoneId zone) {
        final LocalTime local = getTimeStart(zone);
        return String.format("%02d:%02d", local.getHour(), local.getMinute());
    }

    public String getFormattedTimeEnd(final ZoneId zone) {
        final ZonedDateTime endZoned = getFirstClassEndInstant().atZoneSameInstant(zone);
        final ZonedDateTime startZoned = getFirstClassStartInstant().atZoneSameInstant(zone);
        if (endZoned.toLocalDate().isAfter(startZoned.toLocalDate()) && endZoned.toLocalTime().equals(LocalTime.MIDNIGHT)) {
            return "24:00";
        }
        return String.format("%02d:%02d", endZoned.getHour(), endZoned.getMinute());
    }

    public ReservationState getState() {
        return state;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getHours() {
        final long minutes = Duration.between(getFirstClassStartInstant(), getFirstClassEndInstant()).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(MINUTES_PER_HOUR), 2, RoundingMode.HALF_UP);
    }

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

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public WeeklyTimeRange toWeeklyTimeRange() {
        return new WeeklyTimeRange(weekday, timeStart, timeEnd);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof RecurringReservation)) return false;
        return getRecurringReservationId() == ((RecurringReservation) o).getRecurringReservationId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getRecurringReservationId());
    }

}
