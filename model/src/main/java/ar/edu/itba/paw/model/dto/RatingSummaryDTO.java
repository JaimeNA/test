package ar.edu.itba.paw.model.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** A tutor's aggregate rating: the average of their reviews, and how many there are. */
public class RatingSummaryDTO {

    /** A tutor with no reviews yet: no average to show, nothing to round. */
    public static final RatingSummaryDTO EMPTY = new RatingSummaryDTO(null, 0);

    private final BigDecimal average;
    private final int count;

    public RatingSummaryDTO(final BigDecimal average, final int count) {
        this.average = average;
        this.count = count;
    }

    public BigDecimal getAverage() { return average; }
    public int getCount() { return count; }
    public boolean isEmpty() { return count == 0; }

    /** How many of the 5 stars a view should paint filled: the average rounded to the nearest whole star, 0 with no reviews. */
    public int getRoundedStars() {
        return average == null ? 0 : average.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    /**
     * Value equality, not the id-based equality every entity in this codebase
     * uses: this is a computed aggregate, not a row with its own identity.
     * {@code BigDecimal#equals} is scale-sensitive (4.50 != 4.5), so the
     * average is compared with {@code compareTo}, not {@code equals}.
     */
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof RatingSummaryDTO)) return false;
        final RatingSummaryDTO other = (RatingSummaryDTO) o;
        if (count != other.count) return false;
        if (average == null) return other.average == null;
        return other.average != null && average.compareTo(other.average) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(average == null ? null : average.stripTrailingZeros(), count);
    }
}
