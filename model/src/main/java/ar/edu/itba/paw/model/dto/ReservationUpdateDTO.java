package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.ReservationState;

/**
 * The changes a caller asks for on a reservation, whatever its kind. A null
 * status leaves the state alone; {@link #isClassInfoChanged()} tells "leave
 * the class info alone" apart from "clear it" (changed with a null text).
 */
public final class ReservationUpdateDTO {

    private final ReservationState status;
    private final boolean classInfoChanged;
    private final String classInfo;

    private ReservationUpdateDTO(final ReservationState status, final boolean classInfoChanged, final String classInfo) {
        this.status = status;
        this.classInfoChanged = classInfoChanged;
        this.classInfo = classInfo;
    }

    public static ReservationUpdateDTO of(final ReservationState status, final boolean classInfoChanged,
                                          final String classInfo) {
        return new ReservationUpdateDTO(status, classInfoChanged, classInfo);
    }

    public ReservationState getStatus() { return status; }
    public boolean isClassInfoChanged() { return classInfoChanged; }
    public String getClassInfo() { return classInfo; }
}
