package ar.edu.itba.paw.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Review;

public interface ReviewDao {

    void create(long tutorId, long studentId, int rating, String comment);

    void update(long tutorId, long studentId, int rating, String comment);

    Optional<Review> findByTutorAndStudent(long tutorId, long studentId);

    Optional<Review> findById(long reviewId);

    /** The reviews with those ids, each with its student and its tutor's user loaded; no order guaranteed, absent ids are skipped. */
    List<Review> findByIds(Collection<Long> reviewIds);

    /** A tutor's reviews, most recently edited first. */
    PageDTO<Review> findByTutor(long tutorId, int page, int pageSize);

    PageDTO<Review> findByTutorNotReportedByUser(long tutorId, long userId, int page, int pageSize);

    int countByTutor(long tutorId);

    /** One entry per id that has at least one review; an id with none is simply absent. */
    Map<Long, RatingSummaryDTO> getSummaries(List<Long> tutorIds);

    boolean delete(final long reviewId);
}
