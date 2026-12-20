package ar.edu.itba.paw.model.dto;

public class ErrorDTO {
    private String fieldName;
    private String message;

    public ErrorDTO() {

    }

    public ErrorDTO(final String fieldName, final String message) {
        this.fieldName = fieldName;
        this.message = message;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName() {
        this.fieldName = fieldName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage() {
        this.message = message;
    }
}