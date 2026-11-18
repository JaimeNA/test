package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.Reservation;

/**
 * Tutor-editable details for a class (meeting link, physical address, or
 * instructions), posted from the unfolded class card in {@code /classes}.
 */
public class ClassInfoForm {

    private String classInfo;

    /**
     * Validated on the normalized value: the browser submits each line break
     * as CRLF, while the textarea's maxlength counts it as one character, so
     * text that fits in the box would otherwise exceed the limit here.
     */
    @Size(max = Reservation.CLASS_INFO_MAX_LENGTH)
    public String getClassInfo() {
        if (classInfo == null) {
            return null;
        }
        final String normalized = classInfo.replace("\r\n", "\n").trim();
        return normalized.isEmpty() ? null : normalized;
    }

    public void setClassInfo(final String classInfo) {
        this.classInfo = classInfo;
    }
}
