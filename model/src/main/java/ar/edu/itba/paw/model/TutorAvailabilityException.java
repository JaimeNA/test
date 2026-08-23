package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class TutorAvailabilityException {

    private final Long exceptionId;
    private final Long tutorId;
    private final LocalDate exceptionDate;
    private final LocalTime timeStart;
    private final LocalTime timeEnd;
    private final String rationale;

    public TutorAvailabilityException(
            Long exceptionId,
            Long tutorId,
            LocalDate exceptionDate,
            LocalTime timeStart,
            LocalTime timeEnd,
            String rationale
    ) {
        this.exceptionId = exceptionId;
        this.tutorId = tutorId;
        this.exceptionDate = exceptionDate;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.rationale = rationale;
    }

    public Long getExceptionId() {
        return exceptionId;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public LocalDate getExceptionDate() {
        return exceptionDate;
    }

    public LocalTime getTimeStart() {
        return timeStart;
    }

    public LocalTime getTimeEnd() {
        return timeEnd;
    }

    public String getRationale() {
        return rationale;
    }
}
