package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.Reservation;

/**
 * Tutor-editable details for a class (meeting link, physical address, or
 * instructions), posted from the unfolded class card in {@code /classes}.
 */
public class ClassInfoForm {

    @Size(max = Reservation.CLASS_INFO_MAX_LENGTH)
    private String classInfo;

    public String getClassInfo() {
        if (classInfo == null) {
            return null;
        }
        final String trimmed = classInfo.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public void setClassInfo(final String classInfo) {
        this.classInfo = classInfo;
    }
}
