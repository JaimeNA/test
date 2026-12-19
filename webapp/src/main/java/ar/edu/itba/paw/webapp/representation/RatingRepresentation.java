package ar.edu.itba.paw.webapp.representation;

import java.math.BigDecimal;

import ar.edu.itba.paw.model.dto.RatingSummaryDTO;

/** A tutor's rating: the average stars (absent without reviews) and how many reviews it comes from. */
public class RatingRepresentation {

    private BigDecimal average;
    private int count;

    public RatingRepresentation() {
        // For MOXy.
    }

    public static RatingRepresentation of(final RatingSummaryDTO rating) {
        final RatingRepresentation representation = new RatingRepresentation();
        representation.average = rating.getAverage();
        representation.count = rating.getCount();
        return representation;
    }

    public BigDecimal getAverage() { return average; }
    public void setAverage(final BigDecimal average) { this.average = average; }

    public int getCount() { return count; }
    public void setCount(final int count) { this.count = count; }
}
