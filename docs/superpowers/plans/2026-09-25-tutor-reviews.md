# Tutor Reviews (1-5 stars + comment) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let a student who had a `CONFIRMED` class with a tutor, whose time already passed, leave that tutor one editable 1-5 review with an optional comment; show the average as stars on the listing card and the full list + form on the tutor's profile page.

**Architecture:** A new `class_records` table (owned by `ReservationDao`) records, at confirm time, that a class happened — independent of the `reservations` row, which can later be cancelled/deleted. A new `reviews` table (owned by a new `ReviewDao`/`ReviewService`) stores the review, one per `(tutor_id, student_id)`. `ReviewService` depends on `ReservationService` to check eligibility; `TutorService` depends on `ReviewService` to attach a `RatingSummary` to every `Tutor` it returns. No cycles: `ReviewService → ReservationService`, `TutorService → ReviewService`.

**Tech Stack:** Java 21, Spring MVC + JDBC (`NamedParameterJdbcTemplate`), PostgreSQL/HSQLDB, JSP + JSTL, JUnit 5 + Mockito.

**Spec:** the design spec this plan argued from was deleted from the repo by user request right after the design decisions were made (commit `08d372a`, before Task 1) — it is not reachable on disk. This plan is self-contained: every task carries the exact values, code and rationale an implementer needs inline, so nothing here depends on reading the spec file. Do not go looking for it.

## Global Constraints

- Java in the code, comments and commit messages is English; user-visible text lives only in `messages.properties`/`messages_en.properties`, both updated in the same commit as the code that needs a new key.
- `services`: one DAO per service; `@Transactional` on every write, `@Transactional(readOnly = true)` on every read; no N+1; no `verify()`/`doAnswer`+capture in tests; AAA with blank-line-separated `// Arrange`/`// Act`/`// Assert` comments; a service test exercises exactly one service (its collaborators are Mockito mocks).
- `persistence`: exactly one DAO call per test (the method under test); fixtures via raw SQL through `NamedParameterJdbcTemplate.getJdbcOperations()`; no upsert pattern (`INSERT` and `UPDATE` are two explicit DAO methods, never `UPDATE`-then-`INSERT`); lists bound as parameters, never concatenated; a DAO never calls another DAO.
- `webapp` has no automated tests in this entrega (per CLAUDE.md) — its tasks end in a compile check, not a test run; correctness is checked by the manual QA task at the end.
- Every instant is `OffsetDateTime`, never `LocalDateTime`.
- `Tutor`/`Review` `equals`/`hashCode` by id only, matching every other entity in the codebase; `RatingSummary` has no id, so it gets a value-based `equals` (average + count) instead — it is a computed value object, not an entity.
- No SQL string concatenation; page/limit params always bound; a paginated list is always the "1 + 1 queries" shape (ids page, then `WHERE id IN (:ids)`).

## Review Focus

- A comment containing `<script>...</script>` or other HTML must render as literal text on the tutor page, never execute — owned by Task 10 (`<c:out>` on the comment, `white-space: pre-line` in CSS instead of hand-built `<br>`s), checked in Task 13's manual QA step 7.
- A tampered POST with `rating=99` (bypassing the star-picker radios) must come back as a 400, never a 500 or a silently-stored `99` — owned by Task 8 (`@Min(1) @Max(5)` on `ReviewForm.rating`), checked in Task 13 with a raw `curl` call.
- A comment right at or over the 1000-character boundary must be rejected as a validation error, not truncated silently or thrown as a raw DB error — owned by Task 8 (`@Size(max = 1000)` matching the `VARCHAR(1000)` column from Task 1 exactly), checked in Task 13 with `curl`.
- Two near-simultaneous submits of the same eligible student's first review (double click, two tabs) must both survive as "one review, no 500" — the `UNIQUE(tutor_id, student_id)` race — owned and unit-tested in Task 6 (`saveReviewTranslatesADuplicateKeyRaceIntoADomainException`), the one scenario here that *is* fully testable at the service layer without `verify()`.
- A `reviewPage` query param of `0`, a negative number, or one past the last page must show page 1 or a "go to page 1" empty state, never a 500 (`Page.getTotalPages()`'s `Math.ceil` already tolerates a huge page number; `0`/negative needs an explicit clamp) — owned by Task 8, checked in Task 13.

---

## Task 1: Schema — `class_records` and `reviews` tables

**Files:**
- Modify: `persistence/src/main/resources/sql/schema.sql`
- Modify: `persistence/src/test/java/ar/edu/itba/paw/persistence/config/SchemaCreationTest.java`

**Interfaces:**
- Produces: tables `class_records(reservation_id, tutor_id, student_id, time_end)` and `reviews(review_id, tutor_id, student_id, rating, comment, created_at, updated_at)`, the `UNIQUE (tutor_id, student_id)` constraint on `reviews`, and the indexes every later persistence task queries against.

- [ ] **Step 1: Write the failing test**

Add the two new table names to the existing assertion in `SchemaCreationTest`:

```java
    private static final List<String> EXPECTED_TABLES = List.of(
            "USERS", "ROLES", "USER_ROLES", "IMAGES", "TUTOR_PROFILES", "TUTOR_LANGUAGES", "NEIGHBORHOODS",
            "CLASS_RECORDS", "REVIEWS");
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -pl persistence -am test -Dtest=SchemaCreationTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `schemaCreatesAllTables` reports `CLASS_RECORDS`/`REVIEWS` missing.

- [ ] **Step 3: Add the tables to `schema.sql`**

Append at the end of the table-creation block, right after the `reservations` table and before the `CREATE INDEX` block (so the new indexes below sit with the others):

```sql
-- H8.1: a CONFIRMED class that actually happened, recorded independently of
-- the reservations row so it survives that row being cancelled/deleted
-- afterwards — this is what lets a student review a tutor even after
-- cancelling a *different, later* booking with them.
CREATE TABLE IF NOT EXISTS class_records (
    reservation_id BIGINT PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    time_end TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS reviews (
    review_id BIGSERIAL PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES tutor_profiles(tutor_id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tutor_id, student_id)
);
```

Add the matching indexes to the existing `CREATE INDEX` block, right after `idx_reservations_availability_id`:

```sql
CREATE INDEX IF NOT EXISTS idx_class_records_student_tutor
    ON class_records (student_id, tutor_id);

CREATE INDEX IF NOT EXISTS idx_reviews_tutor_updated
    ON reviews (tutor_id, updated_at DESC);
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -pl persistence -am test -Dtest=SchemaCreationTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add persistence/src/main/resources/sql/schema.sql persistence/src/test/java/ar/edu/itba/paw/persistence/config/SchemaCreationTest.java
git commit -m "feat: add class_records and reviews tables"
```

---

## Task 2: Model — `Review`, `RatingSummary`, exceptions, `Tutor.rating`

**Files:**
- Create: `model/src/main/java/ar/edu/itba/paw/model/Review.java`
- Create: `model/src/main/java/ar/edu/itba/paw/model/RatingSummary.java`
- Create: `model/src/main/java/ar/edu/itba/paw/model/exceptions/ReviewNotAllowedException.java`
- Create: `model/src/main/java/ar/edu/itba/paw/model/exceptions/ReviewAlreadyExistsException.java`
- Create: `model/src/main/java/ar/edu/itba/paw/model/exceptions/ReservationAlreadyPastException.java`
- Modify: `model/src/main/java/ar/edu/itba/paw/model/Tutor.java`

**Interfaces:**
- Produces: `Review` (`getReviewId(): long`, `getTutorId(): long`, `getStudentId(): long`, `getAuthorName(): String`, `getRating(): int`, `getComment(): String`, `getCreatedAt()/getUpdatedAt(): OffsetDateTime`), `RatingSummary` (`getAverage(): BigDecimal`, `getCount(): int`, `isEmpty(): boolean`, `getRoundedStars(): int`, static `EMPTY`), `Tutor.getRating(): RatingSummary` and `Tutor.Builder.rating(RatingSummary)`.
- Consumes: nothing (leaf model classes, no Spring, no other modules).

`model` has no test module (see the codebase's existing layout) and CLAUDE.md scopes automated tests to `persistence`/`services` only, so this task has no test step of its own — `RatingSummary.getRoundedStars()`'s rounding and `equals` are exercised indirectly by Task 3's `ReviewJdbcDaoTest` and Task 7's `TutorServiceImplTest`, which is where a bug here would actually surface.

- [ ] **Step 1: Create `Review.java`**

```java
package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * A student's review of a tutor: 1-5 stars plus an optional comment. Carries
 * the author's display name, not a full {@link User} — same reasoning as
 * {@link ReservationWithCounterpart}: the view needs a name, not every
 * column of the author's account.
 */
public class Review {

    private final long reviewId;
    private final long tutorId;
    private final long studentId;
    private final String authorName;
    private final int rating;
    private final String comment;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public Review(
            final long reviewId,
            final long tutorId,
            final long studentId,
            final String authorName,
            final int rating,
            final String comment,
            final OffsetDateTime createdAt,
            final OffsetDateTime updatedAt
    ) {
        this.reviewId = reviewId;
        this.tutorId = tutorId;
        this.studentId = studentId;
        this.authorName = authorName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getReviewId() { return reviewId; }
    public long getTutorId() { return tutorId; }
    public long getStudentId() { return studentId; }
    public String getAuthorName() { return authorName; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Review)) return false;
        return reviewId == ((Review) o).reviewId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(reviewId);
    }
}
```

- [ ] **Step 2: Create `RatingSummary.java`**

```java
package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** A tutor's aggregate rating: the average of their reviews, and how many there are. */
public class RatingSummary {

    /** A tutor with no reviews yet: no average to show, nothing to round. */
    public static final RatingSummary EMPTY = new RatingSummary(null, 0);

    private final BigDecimal average;
    private final int count;

    public RatingSummary(final BigDecimal average, final int count) {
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
        if (!(o instanceof RatingSummary)) return false;
        final RatingSummary other = (RatingSummary) o;
        if (count != other.count) return false;
        if (average == null) return other.average == null;
        return other.average != null && average.compareTo(other.average) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(average == null ? null : average.stripTrailingZeros(), count);
    }
}
```

- [ ] **Step 3: Create the three exceptions**

`model/src/main/java/ar/edu/itba/paw/model/exceptions/ReviewNotAllowedException.java`:

```java
package ar.edu.itba.paw.model.exceptions;

/** The student never had a CONFIRMED class with this tutor whose time already passed. */
public class ReviewNotAllowedException extends RuntimeException {

    private final long studentId;
    private final long tutorId;

    public ReviewNotAllowedException(final long studentId, final long tutorId) {
        super("Student " + studentId + " has no completed class with tutor " + tutorId);
        this.studentId = studentId;
        this.tutorId = tutorId;
    }

    public long getStudentId() { return studentId; }
    public long getTutorId() { return tutorId; }
}
```

`model/src/main/java/ar/edu/itba/paw/model/exceptions/ReviewAlreadyExistsException.java`:

```java
package ar.edu.itba.paw.model.exceptions;

/** Two concurrent submissions from the same student raced past the existence check; only one review survives. */
public class ReviewAlreadyExistsException extends RuntimeException {

    private final long tutorId;
    private final long studentId;

    public ReviewAlreadyExistsException(final long tutorId, final long studentId) {
        super("Student " + studentId + " already reviewed tutor " + tutorId);
        this.tutorId = tutorId;
        this.studentId = studentId;
    }

    public long getTutorId() { return tutorId; }
    public long getStudentId() { return studentId; }
}
```

`model/src/main/java/ar/edu/itba/paw/model/exceptions/ReservationAlreadyPastException.java`:

```java
package ar.edu.itba.paw.model.exceptions;

/** A cancel on a reservation whose time_end already passed: the class already happened, there is nothing left to cancel. */
public class ReservationAlreadyPastException extends RuntimeException {

    private final long reservationId;

    public ReservationAlreadyPastException(final long reservationId) {
        super("Reservation " + reservationId + " already ended");
        this.reservationId = reservationId;
    }

    public long getReservationId() { return reservationId; }
}
```

- [ ] **Step 4: Add `rating` to `Tutor`**

In `model/src/main/java/ar/edu/itba/paw/model/Tutor.java`, add the field, getter, builder field/method and wire it through the constructor, `toBuilder()`:

```java
    private final List<WeeklyTimeRange> availability;
    private final RatingSummary rating;
```

```java
    private Tutor(final Builder builder) {
        ...
        this.availability = Collections.unmodifiableList(builder.availability);
        this.rating = builder.rating;
    }
```

```java
    public List<WeeklyTimeRange> getAvailability() { return availability; }
    public RatingSummary getRating() { return rating; }
```

```java
    public Builder toBuilder() {
        return new Builder(id)
                .user(user)
                .headline(headline)
                .presentation(presentation)
                .published(published)
                .minutesPerClass(minutesPerClass)
                .modalities(modalities)
                .neighborhood(neighborhood)
                .createdAt(createdAt)
                .languages(languages)
                .availability(availability)
                .rating(rating);
    }
```

In the `Builder` class:

```java
        private List<WeeklyTimeRange> availability = Collections.emptyList();
        private RatingSummary rating = RatingSummary.EMPTY;
```

```java
        public Builder availability(final List<WeeklyTimeRange> availability) { this.availability = availability; return this; }
        public Builder rating(final RatingSummary rating) { this.rating = rating; return this; }
```

- [ ] **Step 5: Compile**

Run: `mvn -pl model compile`
Expected: BUILD SUCCESS.

- [ ] **Step 6: Commit**

```bash
git add model/src/main/java/ar/edu/itba/paw/model/Review.java model/src/main/java/ar/edu/itba/paw/model/RatingSummary.java model/src/main/java/ar/edu/itba/paw/model/exceptions/ReviewNotAllowedException.java model/src/main/java/ar/edu/itba/paw/model/exceptions/ReviewAlreadyExistsException.java model/src/main/java/ar/edu/itba/paw/model/exceptions/ReservationAlreadyPastException.java model/src/main/java/ar/edu/itba/paw/model/Tutor.java
git commit -m "feat: add Review, RatingSummary and their exceptions to the model"
```

---

## Task 3: Persistence — `ReviewDao` / `ReviewJdbcDao`

**Files:**
- Create: `persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/ReviewDao.java`
- Create: `persistence/src/main/java/ar/edu/itba/paw/persistence/ReviewJdbcDao.java`
- Create: `persistence/src/test/java/ar/edu/itba/paw/persistence/ReviewJdbcDaoTest.java`

**Interfaces:**
- Consumes: `ar.edu.itba.paw.model.Review`, `ar.edu.itba.paw.model.RatingSummary` (Task 2).
- Produces: `ReviewDao` with `create(long tutorId, long studentId, int rating, String comment): void`, `update(long tutorId, long studentId, int rating, String comment): void`, `findByTutorAndStudent(long tutorId, long studentId): Optional<Review>`, `findByTutor(long tutorId, int page, int pageSize): List<Review>`, `countByTutor(long tutorId): int`, `getSummaries(List<Long> tutorIds): Map<Long, RatingSummary>` — Task 6 (`ReviewServiceImpl`) calls all six.

- [ ] **Step 1: Create the `ReviewDao` interface**

```java
package ar.edu.itba.paw.persistence;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;

public interface ReviewDao {

    void create(long tutorId, long studentId, int rating, String comment);

    void update(long tutorId, long studentId, int rating, String comment);

    Optional<Review> findByTutorAndStudent(long tutorId, long studentId);

    /** A tutor's reviews, most recently edited first. */
    List<Review> findByTutor(long tutorId, int page, int pageSize);

    int countByTutor(long tutorId);

    /** One entry per id that has at least one review; an id with none is simply absent. */
    Map<Long, RatingSummary> getSummaries(List<Long> tutorIds);
}
```

- [ ] **Step 2: Write the failing tests**

```java
package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ReviewJdbcDaoTest {

    @Autowired
    private ReviewJdbcDao reviewDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long tutorId;
    private long studentId;

    @BeforeEach
    void insertParticipants() {
        tutorId = insertUser("tutor@example.com", "Bruno Diaz");
        studentId = insertUser("student@example.com", "Ana Perez");
        insertTutorProfile(tutorId);
    }

    @Test
    void createInsertsAReviewReadableAsARow() {
        reviewDao.create(tutorId, studentId, 4, "Muy buena tutora.");

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT tutor_id, student_id, rating, comment FROM reviews WHERE tutor_id = ? AND student_id = ?",
                tutorId, studentId);
        assertEquals(tutorId, ((Number) row.get("tutor_id")).longValue());
        assertEquals(studentId, ((Number) row.get("student_id")).longValue());
        assertEquals(4, ((Number) row.get("rating")).intValue());
        assertEquals("Muy buena tutora.", row.get("comment"));
    }

    /** The one positive-path test of the JOIN against users: the author's name has to come from the read, not be assumed. */
    @Test
    void findByTutorAndStudentMapsEveryColumnIncludingTheAuthorName() {
        insertReview(tutorId, studentId, 4, "Muy buena tutora.");

        final Review found = reviewDao.findByTutorAndStudent(tutorId, studentId).orElseThrow(AssertionError::new);

        assertEquals(tutorId, found.getTutorId());
        assertEquals(studentId, found.getStudentId());
        assertEquals("Ana Perez", found.getAuthorName());
        assertEquals(4, found.getRating());
        assertEquals("Muy buena tutora.", found.getComment());
    }

    @Test
    void findByTutorAndStudentIsEmptyWhenThereIsNoReview() {
        final Optional<Review> found = reviewDao.findByTutorAndStudent(tutorId, studentId);

        assertTrue(found.isEmpty());
    }

    @Test
    void updateChangesRatingAndComment() {
        insertReview(tutorId, studentId, 2, "Meh.");

        reviewDao.update(tutorId, studentId, 5, "Mejoró mucho.");

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT rating, comment FROM reviews WHERE tutor_id = ? AND student_id = ?", tutorId, studentId);
        assertEquals(5, ((Number) row.get("rating")).intValue());
        assertEquals("Mejoró mucho.", row.get("comment"));
    }

    @Test
    void createTwiceForTheSamePairViolatesTheUniqueConstraint() {
        insertReview(tutorId, studentId, 3, null);

        assertThrows(DataIntegrityViolationException.class,
                () -> reviewDao.create(tutorId, studentId, 4, "Otra vez"));
    }

    @Test
    void findByTutorPaginatesNewestEditFirst() {
        final long otherStudentId = insertUser("other@example.com", "Otro Alumno");
        final long olderReviewStudent = studentId;
        insertReviewAt(tutorId, olderReviewStudent, 3, "Primera", "2026-01-01T00:00:00Z");
        insertReviewAt(tutorId, otherStudentId, 5, "Segunda", "2026-02-01T00:00:00Z");

        final List<Review> firstPage = reviewDao.findByTutor(tutorId, 1, 1);

        assertEquals(1, firstPage.size());
        assertEquals("Segunda", firstPage.get(0).getComment());
    }

    @Test
    void countByTutorCountsOnlyThatTutorsReviews() {
        final long otherTutorId = insertUser("other-tutor@example.com", "Otro Tutor");
        insertTutorProfile(otherTutorId);
        insertReview(otherTutorId, studentId, 5, null);
        insertReview(tutorId, studentId, 4, null);

        final int count = reviewDao.countByTutor(tutorId);

        assertEquals(1, count);
    }

    @Test
    void getSummariesAveragesAndCountsPerTutorSkippingTutorsWithNone() {
        final long otherTutorId = insertUser("other-tutor@example.com", "Otro Tutor");
        insertTutorProfile(otherTutorId);
        final long secondStudentId = insertUser("second-student@example.com", "Otro Alumno");
        insertReview(tutorId, studentId, 4, null);
        insertReview(tutorId, secondStudentId, 2, null);
        final long untouchedTutorId = insertUser("untouched-tutor@example.com", "Sin Reseñas");
        insertTutorProfile(untouchedTutorId);

        final Map<Long, RatingSummary> summaries = reviewDao.getSummaries(
                List.of(tutorId, otherTutorId, untouchedTutorId));

        assertEquals(0, new BigDecimal("3").compareTo(summaries.get(tutorId).getAverage()));
        assertEquals(2, summaries.get(tutorId).getCount());
        assertTrue(summaries.get(otherTutorId) == null || summaries.get(otherTutorId).isEmpty());
        assertTrue(!summaries.containsKey(untouchedTutorId));
    }

    @Test
    void getSummariesWithAnEmptyListNeverQueriesTheDatabase() {
        final Map<Long, RatingSummary> summaries = reviewDao.getSummaries(List.of());

        assertTrue(summaries.isEmpty());
    }

    // --- fixture helpers (raw SQL only) ---

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertTutorProfile(final long id) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, published, minutes_per_class) VALUES (?, TRUE, 60)", id);
    }

    private void insertReview(final long forTutorId, final long forStudentId, final int rating, final String comment) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reviews (tutor_id, student_id, rating, comment) VALUES (?, ?, ?, ?)",
                forTutorId, forStudentId, rating, comment);
    }

    private void insertReviewAt(final long forTutorId, final long forStudentId, final int rating,
                                final String comment, final String updatedAtIso) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reviews (tutor_id, student_id, rating, comment, updated_at) VALUES (?, ?, ?, ?, ?)",
                forTutorId, forStudentId, rating, comment, java.sql.Timestamp.from(java.time.Instant.parse(updatedAtIso)));
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn -pl persistence -am test -Dtest=ReviewJdbcDaoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `ReviewJdbcDao` does not exist yet (compile error).

- [ ] **Step 4: Implement `ReviewJdbcDao`**

```java
package ar.edu.itba.paw.persistence;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;

@Repository
public class ReviewJdbcDao implements ReviewDao {

    private static final String INSERT =
            "INSERT INTO reviews (tutor_id, student_id, rating, comment, created_at, updated_at) "
            + "VALUES (:tutorId, :studentId, :rating, :comment, :now, :now)";

    private static final String UPDATE =
            "UPDATE reviews SET rating = :rating, comment = :comment, updated_at = :now "
            + "WHERE tutor_id = :tutorId AND student_id = :studentId";

    // "r." prefix on every review column: joined against "users" under a
    // second alias, same disambiguation reason as ReservationJdbcDao.
    private static final String SELECT_COLUMNS =
            "r.review_id AS review_id, r.tutor_id AS tutor_id, r.student_id AS student_id, "
            + "s.name AS author_name, r.rating AS rating, r.comment AS comment, "
            + "r.created_at AS created_at, r.updated_at AS updated_at";

    private static final String FROM_JOIN = " FROM reviews r JOIN users s ON s.user_id = r.student_id";

    private static final String SELECT_BY_TUTOR_AND_STUDENT =
            "SELECT " + SELECT_COLUMNS + FROM_JOIN + " WHERE r.tutor_id = :tutorId AND r.student_id = :studentId";

    private static final String SELECT_IDS_BY_TUTOR =
            "SELECT review_id FROM reviews WHERE tutor_id = :tutorId ORDER BY updated_at DESC LIMIT :limit OFFSET :offset";

    private static final String SELECT_BY_IDS =
            "SELECT " + SELECT_COLUMNS + FROM_JOIN + " WHERE r.review_id IN (:ids)";

    private static final String COUNT_BY_TUTOR = "SELECT COUNT(*) FROM reviews WHERE tutor_id = :tutorId";

    private static final String SELECT_SUMMARIES =
            "SELECT tutor_id, AVG(rating) AS avg_rating, COUNT(*) AS review_count "
            + "FROM reviews WHERE tutor_id IN (:tutorIds) GROUP BY tutor_id";

    private static final RowMapper<Review> ROW_MAPPER = (rs, rowNum) -> new Review(
            rs.getLong("review_id"),
            rs.getLong("tutor_id"),
            rs.getLong("student_id"),
            rs.getString("author_name"),
            rs.getInt("rating"),
            rs.getString("comment"),
            offsetOf(rs.getTimestamp("created_at")),
            offsetOf(rs.getTimestamp("updated_at")));

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public ReviewJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public void create(final long tutorId, final long studentId, final int rating, final String comment) {
        jdbcTemplate.update(INSERT, new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("studentId", studentId)
                .addValue("rating", rating)
                .addValue("comment", comment)
                .addValue("now", Timestamp.from(OffsetDateTime.now().toInstant())));
    }

    @Override
    public void update(final long tutorId, final long studentId, final int rating, final String comment) {
        jdbcTemplate.update(UPDATE, new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("studentId", studentId)
                .addValue("rating", rating)
                .addValue("comment", comment)
                .addValue("now", Timestamp.from(OffsetDateTime.now().toInstant())));
    }

    @Override
    public Optional<Review> findByTutorAndStudent(final long tutorId, final long studentId) {
        return jdbcTemplate.query(SELECT_BY_TUTOR_AND_STUDENT, new MapSqlParameterSource()
                        .addValue("tutorId", tutorId)
                        .addValue("studentId", studentId), ROW_MAPPER)
                .stream()
                .findFirst();
    }

    @Override
    public List<Review> findByTutor(final long tutorId, final int page, final int pageSize) {
        // 1 + 1 queries: ids page first, then the full rows for those ids.
        final List<Long> ids = jdbcTemplate.query(SELECT_IDS_BY_TUTOR, new MapSqlParameterSource()
                        .addValue("tutorId", tutorId)
                        .addValue("limit", pageSize)
                        .addValue("offset", (long) (page - 1) * pageSize),
                (rs, rowNum) -> rs.getLong("review_id"));

        if (ids.isEmpty()) {
            return Collections.emptyList();
        }

        final List<Review> reviews = jdbcTemplate.query(
                SELECT_BY_IDS, new MapSqlParameterSource("ids", ids), ROW_MAPPER);
        final Map<Long, Review> byId = reviews.stream()
                .collect(Collectors.toMap(Review::getReviewId, review -> review));

        return ids.stream().map(byId::get).collect(Collectors.toList());
    }

    @Override
    public int countByTutor(final long tutorId) {
        return jdbcTemplate.queryForObject(
                COUNT_BY_TUTOR, new MapSqlParameterSource("tutorId", tutorId), Integer.class);
    }

    @Override
    public Map<Long, RatingSummary> getSummaries(final List<Long> tutorIds) {
        if (tutorIds.isEmpty()) {
            return Collections.emptyMap();
        }

        final Map<Long, RatingSummary> summaries = new HashMap<>();
        jdbcTemplate.query(SELECT_SUMMARIES, new MapSqlParameterSource("tutorIds", tutorIds), rs -> {
            summaries.put(rs.getLong("tutor_id"),
                    new RatingSummary(rs.getBigDecimal("avg_rating"), rs.getInt("review_count")));
        });
        return summaries;
    }

    private static OffsetDateTime offsetOf(final Timestamp timestamp) {
        return timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn -pl persistence -am test -Dtest=ReviewJdbcDaoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS (9 tests).

- [ ] **Step 6: Commit**

```bash
git add persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/ReviewDao.java persistence/src/main/java/ar/edu/itba/paw/persistence/ReviewJdbcDao.java persistence/src/test/java/ar/edu/itba/paw/persistence/ReviewJdbcDaoTest.java
git commit -m "feat: add ReviewDao/ReviewJdbcDao"
```

---

## Task 4: Persistence — `class_records` on `ReservationDao`/`ReservationJdbcDao`

**Files:**
- Modify: `persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/ReservationDao.java`
- Modify: `persistence/src/main/java/ar/edu/itba/paw/persistence/ReservationJdbcDao.java`
- Modify: `persistence/src/test/java/ar/edu/itba/paw/persistence/ReservationJdbcDaoTest.java`

**Interfaces:**
- Produces: `ReservationDao.recordClass(long reservationId, long tutorId, long studentId, OffsetDateTime timeEnd): void`, `deleteClassRecordIfUpcoming(long reservationId, OffsetDateTime now): void`, `hasCompletedClass(long studentId, long tutorId, OffsetDateTime now): boolean` — Task 5 (`ReservationServiceImpl`) calls all three.

- [ ] **Step 1: Add the three methods to `ReservationDao`**

```java
    /** Records that a CONFIRMED reservation's class happened, once, right when it is first confirmed. */
    void recordClass(long reservationId, long tutorId, long studentId, OffsetDateTime timeEnd);

    /** No-op if the class already happened by {@code now}: cancelling something already over does not erase the record. */
    void deleteClassRecordIfUpcoming(long reservationId, OffsetDateTime now);

    /** Whether the student has at least one CONFIRMED class with this tutor whose time_end is at or before {@code now}. */
    boolean hasCompletedClass(long studentId, long tutorId, OffsetDateTime now);
```

- [ ] **Step 2: Write the failing tests**

Add to `ReservationJdbcDaoTest`:

```java
    @Test
    void recordClassInsertsAClassRecord() {
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);

        reservationDao.recordClass(reservationId, tutorId, studentId, utc(11, 0));

        assertEquals(1, countClassRecords(reservationId));
    }

    @Test
    void hasCompletedClassIsTrueWhenTheRecordedClassAlreadyEnded() {
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));

        final boolean completed = reservationDao.hasCompletedClass(studentId, tutorId, utc(11, 0).plusSeconds(1));

        assertTrue(completed);
    }

    @Test
    void hasCompletedClassIsFalseWhenTheRecordedClassHasNotEndedYet() {
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));

        final boolean completed = reservationDao.hasCompletedClass(studentId, tutorId, utc(11, 0).minusSeconds(1));

        assertFalse(completed);
    }

    @Test
    void hasCompletedClassIsFalseWithNoRecordAtAll() {
        final boolean completed = reservationDao.hasCompletedClass(studentId, tutorId, utc(11, 0));

        assertFalse(completed);
    }

    @Test
    void deleteClassRecordIfUpcomingRemovesAFutureRecord() {
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));

        reservationDao.deleteClassRecordIfUpcoming(reservationId, utc(11, 0).minusSeconds(1));

        assertEquals(0, countClassRecords(reservationId));
    }

    @Test
    void deleteClassRecordIfUpcomingLeavesAPastRecordUntouched() {
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));

        reservationDao.deleteClassRecordIfUpcoming(reservationId, utc(11, 0).plusSeconds(1));

        assertEquals(1, countClassRecords(reservationId));
    }
```

Add the matching fixture and count helpers next to `countReservations` — `recordClassInsertsAClassRecord` above is the only test allowed to call `reservationDao.recordClass(...)` (it is the method under test); every other test that needs a `class_records` row already present seeds it with raw SQL instead, same rule as every other fixture in this file:

```java
    private void insertClassRecord(final long reservationId, final long forTutorId, final long forStudentId,
                                   final OffsetDateTime timeEnd) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end) VALUES (?, ?, ?, ?)",
                reservationId, forTutorId, forStudentId, Timestamp.from(timeEnd.toInstant()));
    }

    private int countClassRecords(final long reservationId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM class_records WHERE reservation_id = ?", Integer.class, reservationId);
    }
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn -pl persistence -am test -Dtest=ReservationJdbcDaoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL (compile error — the three DAO methods don't exist yet).

- [ ] **Step 4: Implement the three methods**

Add the SQL constants near the other `private static final String` fields in `ReservationJdbcDao`:

```java
    private static final String INSERT_CLASS_RECORD =
            "INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end) "
            + "VALUES (:reservationId, :tutorId, :studentId, :timeEnd)";

    private static final String DELETE_CLASS_RECORD_IF_UPCOMING =
            "DELETE FROM class_records WHERE reservation_id = :reservationId AND time_end > :now";

    private static final String COUNT_COMPLETED_CLASS =
            "SELECT COUNT(*) FROM class_records WHERE student_id = :studentId AND tutor_id = :tutorId AND time_end <= :now";
```

Add the methods at the end of the class, after `hasOverlappingReservation`:

```java
    @Override
    public void recordClass(final long reservationId, final long tutorId, final long studentId,
                            final OffsetDateTime timeEnd) {
        jdbcTemplate.update(INSERT_CLASS_RECORD, new MapSqlParameterSource()
                .addValue("reservationId", reservationId)
                .addValue("tutorId", tutorId)
                .addValue("studentId", studentId)
                .addValue("timeEnd", Timestamp.from(timeEnd.toInstant())));
    }

    @Override
    public void deleteClassRecordIfUpcoming(final long reservationId, final OffsetDateTime now) {
        jdbcTemplate.update(DELETE_CLASS_RECORD_IF_UPCOMING, new MapSqlParameterSource()
                .addValue("reservationId", reservationId)
                .addValue("now", Timestamp.from(now.toInstant())));
    }

    @Override
    public boolean hasCompletedClass(final long studentId, final long tutorId, final OffsetDateTime now) {
        final Integer count = jdbcTemplate.queryForObject(COUNT_COMPLETED_CLASS, new MapSqlParameterSource()
                .addValue("studentId", studentId)
                .addValue("tutorId", tutorId)
                .addValue("now", Timestamp.from(now.toInstant())), Integer.class);
        return count != null && count > 0;
    }
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn -pl persistence -am test -Dtest=ReservationJdbcDaoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS (all tests, old and new).

- [ ] **Step 6: Commit**

```bash
git add persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/ReservationDao.java persistence/src/main/java/ar/edu/itba/paw/persistence/ReservationJdbcDao.java persistence/src/test/java/ar/edu/itba/paw/persistence/ReservationJdbcDaoTest.java
git commit -m "feat: record and query completed classes on ReservationDao"
```

---

## Task 5: Services — block cancelling a past class, record classes on confirm

**Files:**
- Modify: `service-contracts/src/main/java/ar/edu/itba/paw/services/ReservationService.java`
- Modify: `services/src/main/java/ar/edu/itba/paw/services/ReservationServiceImpl.java`
- Modify: `services/src/test/java/ar/edu/itba/paw/services/ReservationServiceImplTest.java`

**Interfaces:**
- Consumes: `ReservationDao.recordClass/deleteClassRecordIfUpcoming/hasCompletedClass` (Task 4), `ReservationAlreadyPastException` (Task 2).
- Produces: `ReservationService.hasCompletedClassWith(long studentId, long tutorId): boolean` — Task 6 (`ReviewServiceImpl.saveReview`) and Task 8 (`TutorDetailView`) call it. `cancelByTutor`/`cancelByStudent` now throw `ReservationAlreadyPastException` for an already-ended class — Task 9 (`GlobalExceptionHandler`) maps it.

- [ ] **Step 1: Add the interface method and the two `@throws`**

In `ReservationService.java`, add to the javadoc of both `cancelByTutor` and `cancelByStudent`:

```java
     * @throws ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException if the class already happened.
```

And add the new method at the end of the interface:

```java
    /** Whether the student has at least one CONFIRMED, already-ended class with this tutor. */
    boolean hasCompletedClassWith(long studentId, long tutorId);
```

- [ ] **Step 2: Write the failing tests**

Add to `ReservationServiceImplTest` — first the imports:

```java
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
```

and add `eq` to the static Mockito import already there:

```java
import static org.mockito.ArgumentMatchers.eq;
```

Add a fixture helper next to `persisted()`:

```java
    private static Reservation reservationEnding(final OffsetDateTime timeEnd, final ReservationState state) {
        return new Reservation(RESERVATION_ID, TUTOR_ID, STUDENT_ID, Language.EN, null,
                timeEnd.minusHours(1), timeEnd, state,
                new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now(), null);
    }
```

Add the tests:

```java
    @Test
    void cancelByTutorThrowsWhenTheClassAlreadyEnded() {
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(past));

        assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancelByTutor(RESERVATION_ID));
    }

    @Test
    void cancelByStudentThrowsWhenTheClassAlreadyEnded() {
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(past));

        assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancelByStudent(RESERVATION_ID));
    }

    @Test
    void cancelByTutorSucceedsForAConfirmedClassThatHasNotHappenedYet() {
        final Reservation future = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(future));
        when(userService.findById(STUDENT_ID)).thenReturn(Optional.of(
                new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, "es", User.DEFAULT_TIMEZONE, OffsetDateTime.now())));
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(tutor());

        final Reservation cancelled = reservationService.cancelByTutor(RESERVATION_ID);

        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    @Test
    void hasCompletedClassWithIsTrueWhenTheDaoFindsACompletedClass() {
        when(reservationDao.hasCompletedClass(eq(STUDENT_ID), eq(TUTOR_ID), any())).thenReturn(true);

        assertTrue(reservationService.hasCompletedClassWith(STUDENT_ID, TUTOR_ID));
    }

    @Test
    void hasCompletedClassWithIsFalseWhenTheDaoFindsNone() {
        when(reservationDao.hasCompletedClass(eq(STUDENT_ID), eq(TUTOR_ID), any())).thenReturn(false);

        assertFalse(reservationService.hasCompletedClassWith(STUDENT_ID, TUTOR_ID));
    }
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn -pl services -am test -Dtest=ReservationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `hasCompletedClassWith` doesn't exist (compile error), and the cancel-past tests would fail against the current unconditional cancel behavior once it compiles.

- [ ] **Step 4: Implement in `ReservationServiceImpl`**

Add the import:

```java
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
```

Add a private helper right after the class fields/constructor:

```java
    /**
     * A class whose time already passed cannot be cancelled: past that point
     * there is nothing left to cancel, and letting the row disappear would
     * remove the reservation a student might still want to review from (the
     * review itself survives via class_records regardless — see recordClass).
     */
    private static void requireNotAlreadyPast(final Reservation reservation) {
        if (!reservation.getTimeEnd().isAfter(OffsetDateTime.now())) {
            throw new ReservationAlreadyPastException(reservation.getReservationId());
        }
    }
```

Change `cancelByTutor`:

```java
    @Transactional
    @Override
    public Reservation cancelByTutor(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        requireNotAlreadyPast(reservation);
        reservationDao.delete(reservationId);
        reservationDao.deleteClassRecordIfUpcoming(reservationId, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by tutor: id={}", reservationId);

        final User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        eventPublisher.publishEvent(new AfterCommitMailEvent(
                () -> emailService.sendReservationCancelledStudentEmail(student, tutor.getUser(), reservation)));

        return reservation;
    }
```

Change `cancelByStudent` the same way (add the two new lines, keep the rest):

```java
    @Transactional
    @Override
    public Reservation cancelByStudent(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        requireNotAlreadyPast(reservation);
        reservationDao.delete(reservationId);
        reservationDao.deleteClassRecordIfUpcoming(reservationId, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by student: id={}", reservationId);

        final User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        eventPublisher.publishEvent(new AfterCommitMailEvent(
                () -> emailService.sendReservationCancelledTutorEmail(student, tutor.getUser(), reservation)));

        return reservation;
    }
```

Change `confirmReservation` to also record the class, right where it confirms:

```java
    @Transactional
    @Override
    public Reservation confirmReservation(final long reservationId) {
        final Reservation reservation = getById(reservationId);

        if (reservation.getState() != ReservationState.CONFIRMED) {
            reservationDao.confirm(reservationId);
            reservationDao.recordClass(reservationId, reservation.getTutorId(), reservation.getStudentId(),
                    reservation.getTimeEnd());
            LOGGER.info("Reservation confirmed: id={}", reservationId);

            final User student = userService.findById(reservation.getStudentId())
                    .orElseThrow(() -> new ReservationNotFoundException(reservationId));
            final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
            eventPublisher.publishEvent(new AfterCommitMailEvent(
                    () -> emailService.sendReservationConfirmedStudentEmail(student, tutor.getUser(), reservation)));
        }

        return reservation;
    }
```

Add the new method at the end of the class:

```java
    @Transactional(readOnly = true)
    @Override
    public boolean hasCompletedClassWith(final long studentId, final long tutorId) {
        return reservationDao.hasCompletedClass(studentId, tutorId, OffsetDateTime.now());
    }
```

> **Note (Review Focus / spec §9):** that `confirmReservation` actually calls `recordClass`, and that `cancelByTutor`/`cancelByStudent` actually call `deleteClassRecordIfUpcoming`, are *not* asserted by any test in this task — doing so would require `Mockito.verify()`, which CLAUDE.md forbids (it is a side effect that does not change what the method returns). That behavior is exercised by Task 4's DAO tests (the logic itself) and by Task 13's manual QA script (the end-to-end effect).

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn -pl services -am test -Dtest=ReservationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS (all tests, old and new).

- [ ] **Step 6: Commit**

```bash
git add service-contracts/src/main/java/ar/edu/itba/paw/services/ReservationService.java services/src/main/java/ar/edu/itba/paw/services/ReservationServiceImpl.java services/src/test/java/ar/edu/itba/paw/services/ReservationServiceImplTest.java
git commit -m "feat: block cancelling an already-past class, record classes on confirm"
```

---

## Task 6: Services — `ReviewService`/`ReviewServiceImpl`

**Files:**
- Create: `service-contracts/src/main/java/ar/edu/itba/paw/services/ReviewService.java`
- Create: `services/src/main/java/ar/edu/itba/paw/services/ReviewServiceImpl.java`
- Create: `services/src/test/java/ar/edu/itba/paw/services/ReviewServiceImplTest.java`

**Interfaces:**
- Consumes: `ReviewDao` (Task 3), `ReservationService.hasCompletedClassWith` (Task 5), `ReviewNotAllowedException`/`ReviewAlreadyExistsException` (Task 2).
- Produces: `ReviewService.saveReview(long studentId, long tutorId, int rating, String comment): void`, `findOwnReview(long studentId, long tutorId): Optional<Review>`, `getReviews(long tutorId, int page, int pageSize): Page<Review>`, `getSummary(long tutorId): RatingSummary`, `getSummaries(List<Long> tutorIds): Map<Long, RatingSummary>` — Task 7 (`TutorServiceImpl`) calls `getSummary`/`getSummaries`; Task 8 (`TutorDetailView`, `TutorController`) calls `saveReview`, `findOwnReview`, `getReviews`.

- [ ] **Step 1: Create the `ReviewService` interface**

```java
package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;

public interface ReviewService {

    /**
     * Creates the student's review of this tutor, or updates it if they
     * already had one — one review per (tutor, student) pair.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException
     *         if the student never had a CONFIRMED, already-ended class with this tutor.
     * @throws ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException
     *         if two concurrent submissions raced past the existence check.
     */
    void saveReview(long studentId, long tutorId, int rating, String comment);

    /** The student's own review of this tutor, to prefill the edit form. */
    Optional<Review> findOwnReview(long studentId, long tutorId);

    /** A tutor's reviews, most recently edited first. */
    Page<Review> getReviews(long tutorId, int page, int pageSize);

    /** {@link RatingSummary#EMPTY} for a tutor with no reviews. */
    RatingSummary getSummary(long tutorId);

    /** One summary per id that has at least one review; the rest are simply absent. */
    Map<Long, RatingSummary> getSummaries(List<Long> tutorIds);
}
```

- [ ] **Step 2: Write the failing tests**

```java
package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
import ar.edu.itba.paw.persistence.ReviewDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    private static final long TUTOR_ID = 7L;
    private static final long STUDENT_ID = 21L;
    private static final long REVIEW_ID = 100L;

    @Mock
    private ReviewDao reviewDao;

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private static Review review(final int rating) {
        return new Review(REVIEW_ID, TUTOR_ID, STUDENT_ID, "Ana Perez", rating, "Comentario",
                OffsetDateTime.now(), OffsetDateTime.now());
    }

    /**
     * reviewDao is never stubbed here: the eligibility check runs before any
     * DAO call, so if the implementation regressed and skipped it, the
     * unstubbed dao would return Optional.empty()/null defaults and the
     * assertion on the exception type — not on any dao interaction — would
     * be the thing that fails.
     */
    @Test
    void saveReviewThrowsWhenTheStudentNeverHadACompletedClassWithTheTutor() {
        when(reservationService.hasCompletedClassWith(STUDENT_ID, TUTOR_ID)).thenReturn(false);

        final ReviewNotAllowedException thrown = assertThrows(ReviewNotAllowedException.class,
                () -> reviewService.saveReview(STUDENT_ID, TUTOR_ID, 4, "Buena clase"));

        assertEquals(STUDENT_ID, thrown.getStudentId());
        assertEquals(TUTOR_ID, thrown.getTutorId());
    }

    @Test
    void saveReviewTranslatesADuplicateKeyRaceIntoADomainException() {
        when(reservationService.hasCompletedClassWith(STUDENT_ID, TUTOR_ID)).thenReturn(true);
        when(reviewDao.findByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(Optional.empty());
        doThrow(new DuplicateKeyException("duplicate")).when(reviewDao).create(TUTOR_ID, STUDENT_ID, 4, "Buena clase");

        final ReviewAlreadyExistsException thrown = assertThrows(ReviewAlreadyExistsException.class,
                () -> reviewService.saveReview(STUDENT_ID, TUTOR_ID, 4, "Buena clase"));

        assertEquals(TUTOR_ID, thrown.getTutorId());
        assertEquals(STUDENT_ID, thrown.getStudentId());
    }

    @Test
    void findOwnReviewReturnsWhatTheDaoHasForThatPair() {
        final Review review = review(4);
        when(reviewDao.findByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(Optional.of(review));

        final Optional<Review> found = reviewService.findOwnReview(STUDENT_ID, TUTOR_ID);

        assertEquals(Optional.of(review), found);
    }

    @Test
    void findOwnReviewIsEmptyWhenNoneExists() {
        when(reviewDao.findByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(Optional.empty());

        final Optional<Review> found = reviewService.findOwnReview(STUDENT_ID, TUTOR_ID);

        assertTrue(found.isEmpty());
    }

    /** With a zero count the page query is skipped altogether (findByTutor is not stubbed). */
    @Test
    void getReviewsSkipsTheSecondQueryWhenThereAreNoReviews() {
        when(reviewDao.countByTutor(TUTOR_ID)).thenReturn(0);

        final Page<Review> page = reviewService.getReviews(TUTOR_ID, 1, 5);

        assertTrue(page.isEmpty());
        assertEquals(0, page.getTotalItems());
    }

    @Test
    void getReviewsReturnsThePageTheDaoBuilds() {
        final List<Review> found = List.of(review(5), review(3));
        when(reviewDao.countByTutor(TUTOR_ID)).thenReturn(7);
        when(reviewDao.findByTutor(TUTOR_ID, 2, 2)).thenReturn(found);

        final Page<Review> page = reviewService.getReviews(TUTOR_ID, 2, 2);

        assertEquals(found, page.getItems());
        assertEquals(7, page.getTotalItems());
        assertEquals(4, page.getTotalPages());
        assertEquals(2, page.getPage());
    }

    @Test
    void getSummaryReturnsEmptyForATutorWithNoReviews() {
        when(reviewDao.getSummaries(eq(List.of(TUTOR_ID)))).thenReturn(Map.of());

        final RatingSummary summary = reviewService.getSummary(TUTOR_ID);

        assertEquals(RatingSummary.EMPTY, summary);
    }

    @Test
    void getSummaryReturnsWhatTheDaoComputedForThatTutor() {
        final RatingSummary summary = new RatingSummary(new BigDecimal("4.5"), 8);
        when(reviewDao.getSummaries(eq(List.of(TUTOR_ID)))).thenReturn(Map.of(TUTOR_ID, summary));

        final RatingSummary found = reviewService.getSummary(TUTOR_ID);

        assertEquals(summary, found);
    }
}
```

> **Note:** `saveReview`'s create-vs-update dispatch (no prior review → `create`; a prior one → `update`) has no return value to assert and cannot be told apart without `Mockito.verify()` — same category of gap as confirmReservation→recordClass in Task 5. That dispatch is exercised for real by Task 3's `ReviewJdbcDaoTest` (the two DAO methods it dispatches to) and Task 13's manual QA steps 5-6 (leave a review, then edit it, confirm it is one row, not two).

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn -pl services -am test -Dtest=ReviewServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `ReviewServiceImpl` does not exist yet (compile error).

- [ ] **Step 4: Implement `ReviewServiceImpl`**

```java
package ar.edu.itba.paw.services;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
import ar.edu.itba.paw.persistence.ReviewDao;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReviewServiceImpl.class);

    private final ReviewDao reviewDao;
    private final ReservationService reservationService;

    @Autowired
    public ReviewServiceImpl(final ReviewDao reviewDao, final ReservationService reservationService) {
        this.reviewDao = reviewDao;
        this.reservationService = reservationService;
    }

    @Transactional
    @Override
    public void saveReview(final long studentId, final long tutorId, final int rating, final String comment) {
        if (!reservationService.hasCompletedClassWith(studentId, tutorId)) {
            throw new ReviewNotAllowedException(studentId, tutorId);
        }

        if (reviewDao.findByTutorAndStudent(tutorId, studentId).isPresent()) {
            reviewDao.update(tutorId, studentId, rating, comment);
            LOGGER.info("Review updated: tutorId={}, studentId={}", tutorId, studentId);
            return;
        }

        try {
            reviewDao.create(tutorId, studentId, rating, comment);
        } catch (final DuplicateKeyException e) {
            // The UNIQUE(tutor_id, student_id) index is the only source of
            // truth: two concurrent submissions from the same student can
            // both pass the check above; only one of the two inserts.
            throw new ReviewAlreadyExistsException(tutorId, studentId);
        }
        LOGGER.info("Review created: tutorId={}, studentId={}", tutorId, studentId);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<Review> findOwnReview(final long studentId, final long tutorId) {
        return reviewDao.findByTutorAndStudent(tutorId, studentId);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Review> getReviews(final long tutorId, final int page, final int pageSize) {
        final int totalItems = reviewDao.countByTutor(tutorId);
        final List<Review> items = totalItems == 0
                ? Collections.emptyList()
                : reviewDao.findByTutor(tutorId, page, pageSize);
        return new Page<>(items, page, pageSize, totalItems);
    }

    @Transactional(readOnly = true)
    @Override
    public RatingSummary getSummary(final long tutorId) {
        return getSummaries(List.of(tutorId)).getOrDefault(tutorId, RatingSummary.EMPTY);
    }

    @Transactional(readOnly = true)
    @Override
    public Map<Long, RatingSummary> getSummaries(final List<Long> tutorIds) {
        return reviewDao.getSummaries(tutorIds);
    }
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn -pl services -am test -Dtest=ReviewServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS (9 tests).

- [ ] **Step 6: Commit**

```bash
git add service-contracts/src/main/java/ar/edu/itba/paw/services/ReviewService.java services/src/main/java/ar/edu/itba/paw/services/ReviewServiceImpl.java services/src/test/java/ar/edu/itba/paw/services/ReviewServiceImplTest.java
git commit -m "feat: add ReviewService"
```

---

## Task 7: Services — `TutorService` composes `RatingSummary` into `Tutor`

**Files:**
- Modify: `services/src/main/java/ar/edu/itba/paw/services/TutorServiceImpl.java`
- Modify: `services/src/test/java/ar/edu/itba/paw/services/TutorServiceImplTest.java`

**Interfaces:**
- Consumes: `ReviewService.getSummary/getSummaries` (Task 6).
- Produces: `TutorServiceImpl.search`/`getPublishedById` now return `Tutor`s whose `getRating()` is populated — Task 9 (`tutorCard.tag`, `tutor-detail.jsp`) reads it.

- [ ] **Step 1: Write the failing tests**

Add to `TutorServiceImplTest` — imports:

```java
import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

import ar.edu.itba.paw.model.RatingSummary;
```

(`java.math.BigDecimal` and `java.util.List`/`Arrays` are already imported in this file; add only what's missing.) Add `@Mock private ReviewService reviewService;` next to the other mocks:

```java
    @Mock
    private ReviewService reviewService;
```

Add the tests:

```java
    @Test
    void getPublishedByIdComposesTheTutorsRatingSummary() {
        final Tutor tutor = publishedTutor();
        final RatingSummary summary = new RatingSummary(new BigDecimal("4.5"), 8);
        when(tutorDao.findPublishedById(USER_ID)).thenReturn(Optional.of(tutor));
        when(reviewService.getSummary(USER_ID)).thenReturn(summary);

        final Tutor found = tutorService.getPublishedById(USER_ID);

        assertEquals(summary, found.getRating());
    }

    @Test
    void searchComposesRatingSummariesForEveryTutorInThePage() {
        final TutorSearchCriteria criteria = TutorSearchCriteria.builder().build();
        final Tutor tutorA = Tutor.builder(1L).build();
        final Tutor tutorB = Tutor.builder(2L).build();
        final RatingSummary summaryA = new RatingSummary(new BigDecimal("4.5"), 8);
        when(tutorDao.count(criteria)).thenReturn(2);
        when(tutorDao.search(criteria)).thenReturn(List.of(tutorA, tutorB));
        when(reviewService.getSummaries(eq(List.of(1L, 2L)))).thenReturn(Map.of(1L, summaryA));

        final Page<Tutor> page = tutorService.search(criteria);

        final Map<Long, Tutor> byId = page.getItems().stream()
                .collect(Collectors.toMap(Tutor::getId, t -> t));
        assertEquals(summaryA, byId.get(1L).getRating());
        assertEquals(RatingSummary.EMPTY, byId.get(2L).getRating());
    }
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn -pl services -am test -Dtest=TutorServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `getRating()` returns `RatingSummary.EMPTY` (the builder default) in both cases because nothing composes it yet, so the first assertion in each new test fails.

- [ ] **Step 3: Implement in `TutorServiceImpl`**

Add the field and constructor parameter:

```java
    private final TutorDao tutorDao;
    private final UserService userService;
    private final NeighborhoodService neighborhoodService;
    private final ReviewService reviewService;

    @Autowired
    public TutorServiceImpl(final TutorDao tutorDao, final UserService userService,
                            final NeighborhoodService neighborhoodService, final ReviewService reviewService) {
        this.tutorDao = tutorDao;
        this.userService = userService;
        this.neighborhoodService = neighborhoodService;
        this.reviewService = reviewService;
    }
```

Add the imports:

```java
import java.util.Map;
import java.util.stream.Collectors;

import ar.edu.itba.paw.model.RatingSummary;
```

Change `search`:

```java
    @Transactional(readOnly = true)
    @Override
    public Page<Tutor> search(final TutorSearchCriteria criteria) {
        final int totalItems = tutorDao.count(criteria);
        final List<Tutor> tutors = totalItems == 0 ? Collections.emptyList() : tutorDao.search(criteria);

        return new Page<>(withRatings(tutors), criteria.getPage(), criteria.getPageSize(), totalItems);
    }

    /** One grouped query for the whole page, never one lookup per tutor. */
    private List<Tutor> withRatings(final List<Tutor> tutors) {
        if (tutors.isEmpty()) {
            return tutors;
        }
        final List<Long> ids = tutors.stream().map(Tutor::getId).collect(Collectors.toList());
        final Map<Long, RatingSummary> summaries = reviewService.getSummaries(ids);
        return tutors.stream()
                .map(tutor -> tutor.toBuilder()
                        .rating(summaries.getOrDefault(tutor.getId(), RatingSummary.EMPTY))
                        .build())
                .collect(Collectors.toList());
    }
```

Change `getPublishedById`:

```java
    @Transactional(readOnly = true)
    @Override
    public Tutor getPublishedById(final long tutorId) {
        final Tutor tutor = tutorDao.findPublishedById(tutorId)
                .orElseThrow(() -> new TutorNotFoundException(tutorId));
        return tutor.toBuilder()
                .rating(reviewService.getSummary(tutorId))
                .build();
    }
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn -pl services -am test -Dtest=TutorServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS (all tests, old and new).

- [ ] **Step 5: Commit**

```bash
git add services/src/main/java/ar/edu/itba/paw/services/TutorServiceImpl.java services/src/test/java/ar/edu/itba/paw/services/TutorServiceImplTest.java
git commit -m "feat: compose RatingSummary into Tutor from TutorService"
```

---

## Task 8: Web — review submission (form, exceptions, detail view, controller)

**Files:**
- Create: `webapp/src/main/java/ar/edu/itba/paw/webapp/form/ReviewForm.java`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/controller/GlobalExceptionHandler.java`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorDetailView.java`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorController.java`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/controller/ReservationController.java` — its `reserve()` handler calls the old 2-arg `tutorDetailView.of(id, viewerZone)` on a failed booking, which no longer compiles once `TutorDetailView` grows the `viewer`/`reviewPage` parameters below. Change that one call site to `tutorDetailView.of(id, viewerZone, currentUser, 1)` — a fresh render (page 1, no bound review form, since the form that failed is the reservation one, not the review one). `reserve()` already receives `currentUser` as a parameter, so nothing else about its signature changes.

**Interfaces:**
- Consumes: `ReviewService.saveReview/findOwnReview/getReviews` (Task 6), `ReservationService.hasCompletedClassWith` (Task 5), `Review` (Task 2).
- Produces: model attributes `reviewForm` (`ReviewForm`), `reviews` (`Page<Review>`), `canReview` (`Boolean`) on the `/tutors/{id}` view — Task 10 (`tutor-detail.jsp`) reads all three. `POST /tutors/{id}/review`.

`webapp` has no automated tests this entrega; this task's verification is a clean compile, with the real behavior checked in Task 13.

- [ ] **Step 1: Create `ReviewForm`**

```java
package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.Review;

// rating is an unqualified NotNull/Min/Max, same convention as
// TutorProfileForm's hourlyRate — see its own comment for why the
// unqualified message code still resolves (T5.3).
/** The form behind "Tu reseña" / "Editar tu reseña" on a tutor's page. */
public class ReviewForm {

    @NotNull
    @Min(1)
    @Max(5)
    private Integer rating;

    @Size(max = 1000)
    private String comment;

    public static ReviewForm of(final Review review) {
        final ReviewForm form = new ReviewForm();
        form.setRating(review.getRating());
        form.setComment(review.getComment());
        return form;
    }

    public Integer getRating() { return rating; }
    public void setRating(final Integer rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(final String comment) { this.comment = comment; }
}
```

- [ ] **Step 2: Add the three exception handlers to `GlobalExceptionHandler`**

Add the imports:

```java
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
```

Add the handlers, next to `duplicateTutorLanguage`:

```java
    /**
     * A submit for a student who never had a completed class with this
     * tutor: the form only renders when {@code canReview} is true, so this
     * means either tampering or a stale tab left open past that point.
     */
    @ExceptionHandler(ReviewNotAllowedException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void reviewNotAllowed(final ReviewNotAllowedException e) {
    }

    /**
     * Two near-simultaneous submits of the same student's first review on a
     * tutor: the UNIQUE(tutor_id, student_id) index lets only one insert
     * through, the other lands here instead of a raw 500.
     */
    @ExceptionHandler(ReviewAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void reviewAlreadyExists(final ReviewAlreadyExistsException e) {
    }

    /**
     * A cancel on a class whose time already passed: the cancel buttons in
     * classesList.tag do not render for a past class, so this too is
     * tampering or a stale tab.
     */
    @ExceptionHandler(ReservationAlreadyPastException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void reservationAlreadyPast(final ReservationAlreadyPastException e) {
    }
```

- [ ] **Step 3: Extend `TutorDetailView`**

Replace the file with:

```java
package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.ReviewForm;

/**
 * The tutor page. Three handlers render it — the GET, a booking whose form
 * did not validate, and a review whose form did not validate — so what the
 * view needs is assembled here once instead of on every side.
 */
@Component
class TutorDetailView {

    /** Model attribute the booking form on the page binds to. */
    static final String RESERVATION_FORM_ATTRIBUTE = "reservationForm";

    /** The tutor's agenda, projected onto the days the page shows, in the viewer's zone. */
    static final String AVAILABILITY_ATTRIBUTE = "availability";

    /** The hours already taken on those same days, in the viewer's zone. */
    static final String BOOKED_ATTRIBUTE = "booked";

    /** Model attribute the review form on the page binds to. */
    static final String REVIEW_FORM_ATTRIBUTE = "reviewForm";

    /** The tutor's reviews, most recently edited first. */
    static final String REVIEWS_ATTRIBUTE = "reviews";

    /** Whether the viewer is a student who can leave (or edit) a review for this tutor. */
    static final String CAN_REVIEW_ATTRIBUTE = "canReview";

    /** Small on purpose: the page shows the section, not a browsing experience of it. */
    private static final int REVIEWS_PAGE_SIZE = 5;

    private static final String VIEW_NAME = "tutor-detail";

    private final TutorService tutorService;
    private final ReservationService reservationService;
    private final ReviewService reviewService;

    @Autowired
    TutorDetailView(final TutorService tutorService, final ReservationService reservationService,
                    final ReviewService reviewService) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
        this.reviewService = reviewService;
    }

    /** The GET: the review form (if any) is loaded fresh, prefilled from the viewer's own review. */
    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage) {
        return of(tutorId, viewerZone, viewer, reviewPage, null);
    }

    /**
     * A booking or review submit that failed validation reaches this
     * overload with the form Spring already bound the failed request onto
     * ({@code boundForm}), so the student's typed rating/comment and the
     * field errors survive the re-render instead of being overwritten by a
     * freshly loaded one.
     *
     * Both grids are drawn on the viewer's clock, for the seven days that
     * start tomorrow (the viewer's tomorrow): nothing of today is offered, so
     * a block on the page is never one that has already gone by.
     */
    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage,
                    final ReviewForm boundForm) {
        final Tutor tutor = tutorService.getPublishedById(tutorId);
        final LocalDate firstDay = LocalDate.now(viewerZone).plusDays(1);
        final int safeReviewPage = Math.max(reviewPage, 1);

        final boolean canReview = viewer != null
                && reservationService.hasCompletedClassWith(viewer.getUserId(), tutorId);

        final ReviewForm reviewForm = boundForm != null ? boundForm : ownReviewForm(viewer, tutorId);

        return new ModelAndView(VIEW_NAME)
                .addObject("tutor", tutor)
                .addObject(AVAILABILITY_ATTRIBUTE, tutor.agendaFor(viewerZone, firstDay))
                .addObject(BOOKED_ATTRIBUTE, reservationService.getBookedGrid(tutorId, viewerZone, firstDay))
                .addObject(REVIEWS_ATTRIBUTE, reviewService.getReviews(tutorId, safeReviewPage, REVIEWS_PAGE_SIZE))
                .addObject(CAN_REVIEW_ATTRIBUTE, canReview)
                .addObject(REVIEW_FORM_ATTRIBUTE, reviewForm);
    }

    private ReviewForm ownReviewForm(final User viewer, final long tutorId) {
        if (viewer == null) {
            return new ReviewForm();
        }
        return reviewService.findOwnReview(viewer.getUserId(), tutorId)
                .map(ReviewForm::of)
                .orElseGet(ReviewForm::new);
    }
}
```

- [ ] **Step 4: Wire the controller**

In `TutorController.java`, add the field/constructor parameter and the import:

```java
import ar.edu.itba.paw.webapp.form.ReviewForm;
```

```java
    private final TutorService tutorService;
    private final UserService userService;
    private final TutorDetailView tutorDetailView;
    private final LanguageNameMatcher languageNameMatcher;
    private final NeighborhoodService neighborhoodService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;
    private final ReviewService reviewService;

    @Autowired
    public TutorController(final TutorService tutorService, final TutorDetailView tutorDetailView,
                           final LanguageNameMatcher languageNameMatcher,
                           final NeighborhoodService neighborhoodService,
                           final UserService userService,
                           final SessionPrincipalRefresher sessionPrincipalRefresher,
                           final ReviewService reviewService) {
        this.tutorService = tutorService;
        this.userService = userService;
        this.tutorDetailView = tutorDetailView;
        this.languageNameMatcher = languageNameMatcher;
        this.neighborhoodService = neighborhoodService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
        this.reviewService = reviewService;
    }
```

Add the import for `ReviewService`:

```java
import ar.edu.itba.paw.services.ReviewService;
```

Replace the `detail` handler:

```java
    /**
     * The tutor profile. The empty booking form travels with it so the page can
     * bind the enrollment fields; a submission that comes back rejected reaches
     * the same view with the student's own values in it. The grid is painted on
     * the viewer's clock: Spring hands the zone the locale resolver settled on.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}", method = RequestMethod.GET)
    public ModelAndView detail(
            @PathVariable("id") final long id,
            @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm reservationForm,
            @RequestParam(name = "reviewPage", defaultValue = "1") final int reviewPage,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone
    ) {
        return tutorDetailView.of(id, viewerZone, currentUser, reviewPage);
    }

    /**
     * A student's review of this tutor. The author is always the
     * authenticated principal, never a form or path value: nothing here lets
     * one student post a review as another.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}/review", method = RequestMethod.POST)
    public ModelAndView saveReview(
            @PathVariable("id") final long id,
            @Valid @ModelAttribute(TutorDetailView.REVIEW_FORM_ATTRIBUTE) final ReviewForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone
    ) {
        if (errors.hasErrors()) {
            return tutorDetailView.of(id, viewerZone, currentUser, 1, form);
        }

        reviewService.saveReview(currentUser.getUserId(), id, form.getRating(), form.getComment());

        return new ModelAndView("redirect:/tutors/" + id);
    }
```

Add the `@RequestParam` import:

```java
import org.springframework.web.bind.annotation.RequestParam;
```

- [ ] **Step 5: Compile**

Run: `mvn -pl webapp -am compile`
Expected: BUILD SUCCESS.

- [ ] **Step 6: Commit**

```bash
git add webapp/src/main/java/ar/edu/itba/paw/webapp/form/ReviewForm.java webapp/src/main/java/ar/edu/itba/paw/webapp/controller/GlobalExceptionHandler.java webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorDetailView.java webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorController.java
git commit -m "feat: wire review submission into TutorController/TutorDetailView"
```

---

## Task 9: Views/CSS — star tags, tutor card layout, styles

**Files:**
- Create: `webapp/src/main/webapp/WEB-INF/tags/stars.tag`
- Create: `webapp/src/main/webapp/WEB-INF/tags/ratingStars.tag`
- Modify: `webapp/src/main/webapp/WEB-INF/tags/tutorCard.tag`
- Modify: `webapp/src/main/webapp/assets/css/components.css`

**Interfaces:**
- Consumes: `Tutor.getRating(): RatingSummary` (Task 2/7).
- Produces: `<ui:stars filled="..."/>`, `<ui:ratingStars summary="..."/>` — Task 10 (`tutor-detail.jsp`) uses both.

- [ ] **Step 1: Create `stars.tag`**

```jsp
<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="filled" required="true" rtexprvalue="true" type="java.lang.Integer"
             description="how many of the 5 stars render filled, 0-5" %>

<span class="paw-rating-stars">
  <c:forEach begin="1" end="5" var="i">
    <span class="paw-rating-star${i <= filled ? ' filled' : ''}">★</span>
  </c:forEach>
</span>
```

- [ ] **Step 2: Create `ratingStars.tag`**

```jsp
<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="summary" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.RatingSummary" %>

<%-- Nothing renders for a tutor with no reviews yet: no average to show, and
     an empty star row would read as "0 stars", not "unrated". --%>
<c:if test="${summary.count > 0}">
  <span class="paw-rating">
    <ui:stars filled="${summary.roundedStars}" />
    <fmt:formatNumber var="paw_rt_avg" value="${summary.average}" pattern="0.0" />
    <span class="paw-rating-value"><c:out value="${paw_rt_avg}" /></span>
    <span class="paw-rating-count">(${summary.count})</span>
  </span>
</c:if>
```

- [ ] **Step 3: Update `tutorCard.tag`**

Replace the `paw-tutor-card-foot-compact` block:

```jsp
      <div class="paw-tutor-card-foot-compact">
        <span class="paw-tutor-modality-col">
          <span class="paw-tutor-modality">
            <c:if test="${tutor.virtual}"><spring:message code="modality.VIRTUAL" /></c:if>
            <c:if test="${tutor.virtual and tutor.presencial}"> · </c:if>
            <c:if test="${tutor.presencial}"><spring:message code="modality.PRESENCIAL" /></c:if>
            <c:if test="${tutor.presencial and not empty tutor.neighborhood}">
              · <c:out value="${tutor.neighborhood.name}" />
            </c:if>
          </span>
          <ui:ratingStars summary="${tutor.rating}" />
        </span>
        <spring:message var="hourlySuffix" code="tutor.detail.hourlySuffix" htmlEscape="false" />
        <ui:price amount="${tutor.hourlyRate}" suffix="${hourlySuffix}" />
      </div>
```

- [ ] **Step 4: Add the CSS**

Append to `components.css`, right after the existing `.paw-tutor-card-foot-compact` rules (near line 642):

```css
/* ---------- Reviews ---------- */
.paw-tutor-modality-col { display: flex; flex-direction: column; gap: 4px; }

.paw-rating { display: inline-flex; align-items: baseline; gap: 4px; font-size: 13px; }
.paw-rating-stars { letter-spacing: 1px; }
.paw-rating-star { color: rgba(244,241,234,0.35); }
.paw-rating-star.filled { color: var(--paw-gold); }
.paw-rating-value { font-family: var(--paw-font-serif); }
.paw-rating-count { opacity: 0.75; font-family: var(--paw-font-mono); font-size: 11px; }

.paw-reviews-summary { display: flex; align-items: baseline; gap: 12px; }
.paw-reviews-avg { font-family: var(--paw-font-serif); font-size: 36px; color: inherit; }

.paw-review-form {
    background: rgba(244,241,234,0.14);
    border: 1px solid rgba(244,241,234,0.3);
    border-radius: 10px;
    padding: 16px 18px;
    display: flex;
    flex-direction: column;
    gap: 10px;
}
.paw-review-form-title {
    font-weight: 600;
    font-size: 12px;
    text-transform: uppercase;
    letter-spacing: 0.06em;
    font-family: var(--paw-font-mono);
    opacity: 0.85;
}
.paw-review-form .paw-field-label,
.paw-review-form .paw-field-hint { color: var(--paw-cream); opacity: 0.85; }
.paw-review-form .paw-input {
    background: rgba(0,0,0,0.15);
    border-color: rgba(244,241,234,0.3);
    color: var(--paw-cream);
}

/* Classic CSS-only star picker: radios in reverse DOM order (5,4,3,2,1) laid
   out with row-reverse, so ":checked ~ label" (every *later* radio in the
   reversed DOM = every *lower* star on screen) lights up every star up to
   and including the one picked. */
.paw-review-star-picker { display: flex; flex-direction: row-reverse; gap: 4px; }
.paw-review-star-picker input { position: absolute; opacity: 0; width: 0; height: 0; }
.paw-review-star-picker label { font-size: 26px; line-height: 1; cursor: pointer; color: rgba(244,241,234,0.35); }
.paw-review-star-picker input:checked ~ label,
.paw-review-star-picker input:hover ~ label,
.paw-review-star-picker label:hover ~ label { color: var(--paw-gold); }

.paw-review-list { display: flex; flex-direction: column; gap: 10px; }
.paw-review-card {
    background: rgba(244,241,234,0.08);
    border: 1px solid rgba(244,241,234,0.25);
    border-radius: 10px;
    padding: 14px 16px;
    color: var(--paw-cream);
}
.paw-review-card .paw-rating-star { color: rgba(244,241,234,0.35); }
.paw-review-card .paw-rating-star.filled { color: var(--paw-gold); }
.paw-review-head { display: flex; justify-content: space-between; align-items: baseline; gap: 12px; flex-wrap: wrap; }
.paw-review-author { font-weight: 600; font-size: 14px; }
.paw-review-date { font-size: 12px; font-family: var(--paw-font-mono); opacity: 0.85; }
.paw-review-text {
    font-size: 14px;
    line-height: 1.5;
    margin: 8px 0 0;
    opacity: 0.9;
    white-space: pre-line;
    overflow-wrap: anywhere;
}
```

- [ ] **Step 5: Compile**

Run: `mvn -pl webapp -am compile`
Expected: BUILD SUCCESS (JSP tag files are not compiled by `mvn compile`; this only checks the Java side did not break — the JSPs themselves are checked when the app starts, in Task 13).

- [ ] **Step 6: Commit**

```bash
git add webapp/src/main/webapp/WEB-INF/tags/stars.tag webapp/src/main/webapp/WEB-INF/tags/ratingStars.tag webapp/src/main/webapp/WEB-INF/tags/tutorCard.tag webapp/src/main/webapp/assets/css/components.css
git commit -m "feat: add star rating tags and card layout for reviews"
```

---

## Task 10: Views — reviews section on the tutor page, hide Cancel on past classes

**Files:**
- Modify: `webapp/src/main/webapp/WEB-INF/views/tutor-detail.jsp`
- Modify: `webapp/src/main/webapp/WEB-INF/tags/classesList.tag`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/jsp/PawFunctions.java` — adds `nowUtc()`/`isAfter(...)`.
- Modify: `webapp/src/main/webapp/WEB-INF/paw.tld` — registers those two new EL functions (same file that already declares `asDate`).

**Interfaces:**
- Consumes: `tutor` (`Tutor`), `reviews` (`Page<Review>`), `canReview` (`Boolean`), `reviewForm` (`ReviewForm`) model attributes (Task 8); `<ui:ratingStars>`/`<ui:stars>` (Task 9).

- [ ] **Step 1: Add the reviews section to `tutor-detail.jsp`**

Insert right after the "Sobre mí" `paw-detail-section` block (after its closing `</section>`) and before the booking panel's `<div class="paw-tutor-panel ...">`:

```jsp
        <c:if test="${canReview or tutor.rating.count > 0}">
        <section class="paw-detail-section">
            <h2 class="paw-detail-section-title"><spring:message code="tutor.detail.reviewsTitle" /></h2>

            <c:if test="${tutor.rating.count > 0}">
                <div class="paw-reviews-summary">
                    <fmt:formatNumber var="reviewsAvgText" value="${tutor.rating.average}" pattern="0.0" />
                    <span class="paw-reviews-avg"><c:out value="${reviewsAvgText}" /></span>
                    <ui:stars filled="${tutor.rating.roundedStars}" />
                    <c:choose>
                        <c:when test="${tutor.rating.count == 1}">
                            <span><spring:message code="tutor.detail.reviewsSummarySingular" /></span>
                        </c:when>
                        <c:otherwise>
                            <spring:message var="reviewsSummaryText" code="tutor.detail.reviewsSummaryPlural"
                                            arguments="${tutor.rating.count}" htmlEscape="false" />
                            <span><c:out value="${reviewsSummaryText}" /></span>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:if>

            <c:if test="${canReview and tutor.rating.count == 0}">
                <p><spring:message code="tutor.detail.reviewsBeFirst" /></p>
            </c:if>

            <c:if test="${canReview}">
                <form:form modelAttribute="reviewForm" method="post" cssClass="paw-review-form"
                           action="${pageContext.request.contextPath}/tutors/${tutor.id}/review">
                    <c:if test="${not empty _csrf}">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                    </c:if>
                    <span class="paw-review-form-title">
                        <c:choose>
                            <c:when test="${not empty reviewForm.rating}">
                                <spring:message code="tutor.detail.reviewFormTitleEdit" />
                            </c:when>
                            <c:otherwise>
                                <spring:message code="tutor.detail.reviewFormTitleNew" />
                            </c:otherwise>
                        </c:choose>
                    </span>

                    <spring:message var="reviewRatingLabel" code="tutor.detail.reviewRatingLabel" htmlEscape="false" />
                    <span class="paw-field-label"><c:out value="${reviewRatingLabel}" /></span>
                    <div class="paw-review-star-picker" role="radiogroup" aria-label="${reviewRatingLabel}">
                        <form:radiobutton path="rating" id="review-rating-5" value="5" />
                        <label for="review-rating-5">★</label>
                        <form:radiobutton path="rating" id="review-rating-4" value="4" />
                        <label for="review-rating-4">★</label>
                        <form:radiobutton path="rating" id="review-rating-3" value="3" />
                        <label for="review-rating-3">★</label>
                        <form:radiobutton path="rating" id="review-rating-2" value="2" />
                        <label for="review-rating-2">★</label>
                        <form:radiobutton path="rating" id="review-rating-1" value="1" />
                        <label for="review-rating-1">★</label>
                    </div>
                    <form:errors path="rating" element="span" cssClass="paw-field-error" />

                    <spring:message var="reviewCommentLabel" code="tutor.detail.reviewCommentLabel" htmlEscape="false" />
                    <spring:message var="reviewCommentHint" code="tutor.detail.reviewCommentHint" htmlEscape="false" />
                    <ui:input path="comment" label="${reviewCommentLabel}" type="textarea" rows="3" hint="${reviewCommentHint}" />

                    <spring:message var="reviewSubmitText" code="tutor.detail.reviewSubmit" htmlEscape="false" />
                    <ui:button text="${reviewSubmitText}" type="oncolor" htmlType="submit" />
                </form:form>
            </c:if>

            <c:if test="${tutor.rating.count > 0}">
                <div class="paw-review-list">
                    <c:forEach var="review" items="${reviews.items}">
                        <div class="paw-review-card">
                            <div class="paw-review-head">
                                <span class="paw-review-author"><c:out value="${review.authorName}" /></span>
                                <fmt:formatDate var="reviewDateText" value="${paw:asDate(review.updatedAt)}" dateStyle="medium" type="date" />
                                <span class="paw-review-date"><c:out value="${reviewDateText}" /></span>
                            </div>
                            <ui:stars filled="${review.rating}" />
                            <c:if test="${not empty review.comment}">
                                <p class="paw-review-text"><c:out value="${review.comment}" /></p>
                            </c:if>
                        </div>
                    </c:forEach>
                </div>
            </c:if>
        </section>
        </c:if>
```

Add the `fmt` and `paw` taglibs to the top of the file, next to the existing `taglib` directives:

```jsp
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
```

- [ ] **Step 2: Hide the Cancel button for a class that already ended**

`classesList.tag` needs to know "is `now` after this reservation's `timeEnd`", entirely in `OffsetDateTime` — EL's `>` only reliably compares numbers, not two arbitrary `Comparable`s, so this goes through a tiny named function instead of a raw operator, same reasoning as the existing `paw:asDate`. Add both to `PawFunctions`:

```java
    public static OffsetDateTime nowUtc() {
        return OffsetDateTime.now();
    }

    public static boolean isAfter(final OffsetDateTime a, final OffsetDateTime b) {
        return a != null && b != null && a.isAfter(b);
    }
```

In `classesList.tag`, add the taglib directive and the `now` variable once, right after the existing `<%@ attribute %>` declarations:

```jsp
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
```

```jsp
<c:set var="now" value="${paw:nowUtc()}" />
```

Wrap both existing `CONFIRMED`-state cancel forms with an "is this still upcoming" check. The tutor's branch, change:

```jsp
                                <c:if test="${row.reservation.state == 'CONFIRMED'}">
                                    <form method="post" action="<c:url value='/reservations/${row.reservation.reservationId}/cancel-tutor'/>"
```

to:

```jsp
                                <c:if test="${row.reservation.state == 'CONFIRMED' and paw:isAfter(row.reservation.timeEnd, now)}">
                                    <form method="post" action="<c:url value='/reservations/${row.reservation.reservationId}/cancel-tutor'/>"
```

The student's branch (its state is always `CONFIRMED` by the time this tag reaches it — see the existing `<c:otherwise>` above it), change:

```jsp
                            <c:otherwise>
                                <form method="post" action="<c:url value='/reservations/${row.reservation.reservationId}/cancel-student'/>"
```

to:

```jsp
                            <c:otherwise>
                                <c:if test="${paw:isAfter(row.reservation.timeEnd, now)}">
                                <form method="post" action="<c:url value='/reservations/${row.reservation.reservationId}/cancel-student'/>"
```

and close that new `<c:if>` right after the existing `</form>` for that branch, before its `</c:otherwise>`.

- [ ] **Step 3: Register the new EL functions**

The file is `webapp/src/main/webapp/WEB-INF/paw.tld`. It currently declares one `<function>` (`asDate`). Add two more `<function>` entries right after it, same `<function-class>` (`ar.edu.itba.paw.webapp.jsp.PawFunctions`), same pattern:

```xml
    <function>
        <description>Now, as an instant — the "current time" EL has no literal for.</description>
        <name>nowUtc</name>
        <function-class>ar.edu.itba.paw.webapp.jsp.PawFunctions</function-class>
        <function-signature>java.time.OffsetDateTime nowUtc()</function-signature>
    </function>

    <function>
        <description>Whether the first instant is after the second — EL's &gt; does not reliably compare two OffsetDateTimes.</description>
        <name>isAfter</name>
        <function-class>ar.edu.itba.paw.webapp.jsp.PawFunctions</function-class>
        <function-signature>boolean isAfter(java.time.OffsetDateTime, java.time.OffsetDateTime)</function-signature>
    </function>
```

- [ ] **Step 4: Compile and start the app once to catch JSP errors**

Run: `mvn -pl webapp -am clean package -DskipTests`
Run: `mvn -pl webapp jetty:run` (per README; needs JDK 21 and `-Duser.timezone=America/Argentina/Buenos_Aires`, see the run-jetty note if it 503s), then load `/` and a `/tutors/{id}` page once in a browser or via `curl` to confirm no JSP compilation error (a broken tag shows as a 500 with a JSP compile stack trace).
Expected: page renders, no 500.

- [ ] **Step 5: Commit**

```bash
git add webapp/src/main/webapp/WEB-INF/views/tutor-detail.jsp webapp/src/main/webapp/WEB-INF/tags/classesList.tag webapp/src/main/java/ar/edu/itba/paw/webapp/jsp/PawFunctions.java webapp/src/main/webapp/WEB-INF/*.tld
git commit -m "feat: show reviews on the tutor page, hide Cancel on past classes"
```

---

## Task 11: i18n — new keys in both bundles

**Files:**
- Modify: `webapp/src/main/resources/i18n/messages.properties`
- Modify: `webapp/src/main/resources/i18n/messages_en.properties`

**Interfaces:**
- Consumes: nothing.
- Produces: every `spring:message code="..."` added in Tasks 8-10.

- [ ] **Step 1: Add the Spanish keys**

Append to `messages.properties`, near the other `tutor.detail.*` keys:

```properties
tutor.detail.reviewsTitle=Reseñas de alumnos
tutor.detail.reviewsSummarySingular=Basada en 1 reseña
tutor.detail.reviewsSummaryPlural=Basado en {0} reseñas
tutor.detail.reviewsBeFirst=Todavía no tiene reseñas. ¡Sé el primero en dejar la tuya!
tutor.detail.reviewFormTitleNew=Tu reseña
tutor.detail.reviewFormTitleEdit=Editar tu reseña
tutor.detail.reviewRatingLabel=Tu puntaje
tutor.detail.reviewCommentLabel=Comentario (opcional)
tutor.detail.reviewCommentHint=Hasta 1000 caracteres.
tutor.detail.reviewSubmit=Guardar reseña
NotNull.rating=Elegí un puntaje de 1 a 5.
Min.rating=El puntaje tiene que ser entre 1 y 5.
Max.rating=El puntaje tiene que ser entre 1 y 5.
Size.comment=El comentario no puede superar los 1000 caracteres.
```

- [ ] **Step 2: Add the English keys**

Append to `messages_en.properties`, same order:

```properties
tutor.detail.reviewsTitle=Student reviews
tutor.detail.reviewsSummarySingular=Based on 1 review
tutor.detail.reviewsSummaryPlural=Based on {0} reviews
tutor.detail.reviewsBeFirst=No reviews yet. Be the first to leave yours!
tutor.detail.reviewFormTitleNew=Your review
tutor.detail.reviewFormTitleEdit=Edit your review
tutor.detail.reviewRatingLabel=Your rating
tutor.detail.reviewCommentLabel=Comment (optional)
tutor.detail.reviewCommentHint=Up to 1000 characters.
tutor.detail.reviewSubmit=Save review
NotNull.rating=Pick a rating from 1 to 5.
Min.rating=The rating has to be between 1 and 5.
Max.rating=The rating has to be between 1 and 5.
Size.comment=The comment cannot be over 1000 characters.
```

- [ ] **Step 3: Verify**

Run: `mvn -pl webapp -am compile`
Expected: BUILD SUCCESS (properties files are resources, not compiled, but this confirms nothing else broke).

- [ ] **Step 4: Commit**

```bash
git add webapp/src/main/resources/i18n/messages.properties webapp/src/main/resources/i18n/messages_en.properties
git commit -m "feat: add i18n keys for tutor reviews"
```

---

## Task 12: Migration — backfill `class_records` for existing classes

**Files:**
- Create: `persistence/src/main/resources/sql/migration-007-class-records-backfill.sql`

**Interfaces:**
- Consumes: nothing — this runs by hand against the deployed Postgres database, once, outside of `schema.sql` and outside the test suite (same convention as `migration-001`..`migration-006`).

- [ ] **Step 1: Create the migration file**

```sql
-- Backfills class_records for CONFIRMED reservations whose class already
-- happened before this iteration shipped, so students don't lose the
-- ability to review a tutor just because their class predates class_records.
-- Run by hand against Postgres when deploying this iteration; never at
-- application startup (CLAUDE.md: data migrations are not startup logic),
-- and not exercised by the test suite (that starts from an empty schema).
INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end)
SELECT r.reservation_id, r.tutor_id, r.student_id, r.time_end
FROM reservations r
WHERE r.state = 'CONFIRMED' AND r.time_end < now()
ON CONFLICT (reservation_id) DO NOTHING;
```

- [ ] **Step 2: Commit**

```bash
git add persistence/src/main/resources/sql/migration-007-class-records-backfill.sql
git commit -m "chore: add class_records backfill migration"
```

---

## Task 12.5 (erratum): break the circular bean dependency found booting the app for Task 13

**Discovered live, not by any per-task review:** the app fails to start at all —
`UnsatisfiedDependencyException` / `BeanCurrentlyInCreationException` on
`reservationServiceImpl`. The real dependency graph, once Task 7 added
`TutorService → ReviewService`, is a 3-node cycle that no single task's diff
could show, because `ReservationServiceImpl → TutorService` already existed
in the codebase before this feature (it's how `confirmReservation`/`cancelBy*`
look up the tutor for the cancellation email) and no task touched that line:

```
ReservationServiceImpl --(ctor param 2, pre-existing)--> TutorService
TutorServiceImpl       --(ctor param 4, Task 7)-------->  ReviewService
ReviewServiceImpl      --(ctor param 2, Task 6)-------->  ReservationService  -- back to the start
```

**Files:**
- Modify: `services/src/main/java/ar/edu/itba/paw/services/ReviewServiceImpl.java`

**Fix:** break the cycle at its weakest edge — `ReviewServiceImpl`'s dependency
on `ReservationService` is only exercised inside `saveReview` (the eligibility
check), never during construction, so a `@Lazy` proxy there costs nothing and
resolves cleanly once `reservationServiceImpl` finishes creating:

```java
import org.springframework.context.annotation.Lazy;
```

```java
    @Autowired
    public ReviewServiceImpl(final ReviewDao reviewDao, @Lazy final ReservationService reservationService) {
        this.reviewDao = reviewDao;
        this.reservationService = reservationService;
    }
```

No test changes needed — `ReviewServiceImplTest` uses `@InjectMocks`/`@Mock`,
which never goes through Spring's container, so `@Lazy` (a container-only
annotation) doesn't affect it. Verify with `mvn -pl services -am test -Dtest=ReviewServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false` (still green) and then a live boot: `mvn -pl webapp -am clean package -DskipTests`, then `.\run.ps1` (or `mvn -pl webapp jetty:run -Duser.timezone=America/Argentina/Buenos_Aires` with JDK 21 + the `paw-pg` Postgres container up), confirm `[INFO] Started Jetty Server` with no `ERROR`/`UnsatisfiedDependencyException` afterward, and `curl -s -o /dev/null -w "%{http_code}" http://localhost:8000/` returns `200`.

- [ ] **Step 1: Apply the fix, run the service test, boot the app, commit**

```bash
git add services/src/main/java/ar/edu/itba/paw/services/ReviewServiceImpl.java
git commit -m "fix: break circular bean dependency between Reservation/Tutor/Review services"
```

---

## Task 13: Manual QA — Chrome + tampering checks

No files change in this task; it is the verification pass the Review Focus items and the confirm/cancel/dispatch gaps from Tasks 5-6 depend on. Do this on a real running instance (`mvn -pl webapp -am clean package -DskipTests && mvn -pl webapp jetty:run`), with at least two accounts: a tutor and a student who has one `CONFIRMED` past class, one `PENDING` past class, and one `CONFIRMED` future class, all with the same tutor.

- [ ] **Step 1: Empty states**

Open a tutor with zero reviews on `/`: no stars on the card. Open their `/tutors/{id}`: no reviews section at all if you are not eligible to review; if you are logged in as an eligible student, the section appears with only "Todavía no tiene reseñas..." and the form, no summary/list.

- [ ] **Step 2: Eligibility gating**

As the student: confirm the form does **not** appear against this tutor while your only classes with them are the `PENDING` past one and the `CONFIRMED` future one. Have the tutor confirm the past `PENDING` one (via "Mis clases" → Accept) — reload the tutor's page: the form now appears.

- [ ] **Step 3: Create, then edit**

Submit a 4-star review with a comment. Reload: the tarjeta on `/` now shows stars; the tutor's page shows the review in the list, and the form now says "Editar tu reseña" prefilled with 4 stars. Change to 5 stars, save, reload: still exactly one review in the list (not two), now 5 stars.

- [ ] **Step 4: XSS**

Edit the review's comment to `<script>alert(1)</script>` and save. Reload the tutor's page: the literal text shows in the card, no alert fires. View source to confirm it is `&lt;script&gt;...` in the HTML, not a raw `<script>` tag.

- [ ] **Step 5: Cancel on a past class is gone from the UI, and blocked server-side**

On "Mis clases", confirm the row for the already-confirmed, already-past class has no Cancel button. Then, with the app running, use `curl` to attempt it directly (replace `<id>` and cookie/session as needed for an authenticated session, or run this from the browser's own devtools "fetch" against the same origin so the session cookie is attached):

```bash
curl -i -X POST http://localhost:8080/reservations/<past-confirmed-reservation-id>/cancel-student \
  -H "Cookie: <your session cookie>"
```

Expected: `HTTP/1.1 400`, not 500, and the reservation still exists afterward (check "Mis clases" again).

- [ ] **Step 6: Tampered rating**

```bash
curl -i -X POST http://localhost:8080/tutors/<tutor-id>/review \
  -H "Cookie: <your session cookie>" \
  --data "rating=99&comment=intento+de+tamper"
```

Expected: not a 500, and no review with `rating=99` shows up afterward on the tutor's page (either a 400, or the review form re-renders with a validation error, depending on whether CSRF is attached — either outcome is acceptable here; a raw stack trace is not).

- [ ] **Step 7: Comment length boundary**

```bash
curl -i -X POST http://localhost:8080/tutors/<tutor-id>/review \
  -H "Cookie: <your session cookie>" \
  --data "rating=5&comment=$(python3 -c "print('a'*1001)")"
```

Expected: not a 500, not silently truncated to 1000 chars and saved — either a 400 or the form re-rendering with the `Size.comment` validation error.

- [ ] **Step 8: `reviewPage` edge cases**

Visit `/tutors/<tutor-id>?reviewPage=0`, `?reviewPage=-1`, and `?reviewPage=999`. Expected: no 500 on any of the three; the first two show the same as `reviewPage=1`, the third shows an empty-but-valid state (the section title/summary still render if `count > 0`; the list is simply empty for that page).

- [ ] **Step 9: Second reservation, first review untouched**

As the student, book and have the tutor confirm a **second**, different, future class with the same tutor. Confirm the review you already left is unaffected (still there, unchanged) — nothing about a new reservation should touch an existing review.

- [ ] **Step 10: Other language**

Switch the account's locale to English (`/profile`) and repeat step 1 and step 3's happy path once: the section title, form labels and summary all read in English, no leftover Spanish string, no `{0}` placeholder.

Report back here (in this conversation, not as a file) whether all ten passed, and paste the exact failure for any that did not — the next step depends on all ten being green.

---

## Task 14: Cleanup — remove the plan itself from the repo

The design spec (`docs/superpowers/specs/2026-09-25-tutor-reviews-design.md`)
was already removed ahead of schedule, in its own commit, before Task 1
started — the user asked for it gone as soon as the UI decisions it existed
for were made, rather than waiting for this task.

**Files:**
- Delete: `docs/superpowers/plans/2026-09-25-tutor-reviews.md` (this plan)

Do this task **last**, only after Task 13 reports all ten checks green, and
only after asking the user to confirm — CLAUDE.md ("sin ... planes de
agente" in the repo) says this file should not ship either, but deleting
the plan mid-execution would strand any in-flight fix-loop or final review
that still needs to read it.

- [ ] **Step 1: Confirm with the user, then delete the plan file**

```bash
git rm docs/superpowers/plans/2026-09-25-tutor-reviews.md
```

- [ ] **Step 2: Commit**

```bash
git commit -m "chore: remove implementation plan, not meant to ship in the repo"
```
