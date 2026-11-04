package ar.edu.itba.paw.model.exceptions;

/**
 * Thrown when minimum or maximum advance notice days are outside allowed limits
 * or when minimum advance notice exceeds maximum advance booking.
 */
public class InvalidAdvanceDaysException extends RuntimeException {

    private final int minAdvanceDays;
    private final int maxAdvanceDays;

    public InvalidAdvanceDaysException(final int minAdvanceDays, final int maxAdvanceDays) {
        super("Invalid advance days range: min " + minAdvanceDays + ", max " + maxAdvanceDays);
        this.minAdvanceDays = minAdvanceDays;
        this.maxAdvanceDays = maxAdvanceDays;
    }

    public int getMinAdvanceDays() {
        return minAdvanceDays;
    }

    public int getMaxAdvanceDays() {
        return maxAdvanceDays;
    }
}
