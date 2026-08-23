package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class TutorAvailabilityException {

    private Long exceptionId;
    private Long tutorId;
    private LocalDate exceptionDate;
    private LocalTime timeStart;
    private LocalTime timeEnd;
    private String rationale;

    public TutorAvailabilityException() {
    }

    public TutorAvailabilityException(
            Long tutorId,
            LocalDate exceptionDate,
            LocalTime timeStart,
            LocalTime timeEnd,
            String rationale
    ) {
        this.tutorId = tutorId;
        this.exceptionDate = exceptionDate;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.rationale = rationale;
    }

    public Long getExceptionId() {
        return exceptionId;
    }

    public void setExceptionId(Long exceptionId) {
        this.exceptionId = exceptionId;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public void setTutorId(Long tutorId) {
        this.tutorId = tutorId;
    }

    public LocalDate getExceptionDate() {
        return exceptionDate;
    }

    public void setExceptionDate(LocalDate exceptionDate) {
        this.exceptionDate = exceptionDate;
    }

    public LocalTime getTimeStart() {
        return timeStart;
    }

    public void setTimeStart(LocalTime timeStart) {
        this.timeStart = timeStart;
    }

    public LocalTime getTimeEnd() {
        return timeEnd;
    }

    public void setTimeEnd(LocalTime timeEnd) {
        this.timeEnd = timeEnd;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }
}
