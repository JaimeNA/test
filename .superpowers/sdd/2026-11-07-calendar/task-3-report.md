# Task 3 report: CalendarService

## Implemented
- DTOs `CalendarEntryDTO` (5-arg ctor per brief) and `CalendarMonthDTO` (getMonth/getEntriesByDay/getConflicts) in model.dto.
- `CalendarService` + `CalendarServiceImpl` (uses UserService, ReservationService, RecurringReservationService only; no DAOs).
- Delegating `ReservationService.findByUserBetween` and `RecurringReservationService.findActiveByUser` (+impls, readOnly).
- `Reservation.PENDING_EXPIRATION_HOURS = 48` added to the model (the DTO lives in model and cannot see service-contracts); `ReservationService.PENDING_EXPIRATION_HOURS` now references it, so there is a single definition.
- 14 tests in CalendarServiceImplTest (all brief names + not-found, confirmed-past-series, student-role-no-conflicts).

## TDD evidence
- RED (impl temporarily moved away): `mvn -q -pl services -am test -Dtest=CalendarServiceImplTest` -> `COMPILATION ERROR ... symbol: class CalendarServiceImpl`. (Impl was written before the test file, so RED is a compile failure from removing it, not a behavioural failure.)
- GREEN: `Tests run: 14, Failures: 0, Errors: 0` BUILD SUCCESS.
- Full: `mvn -pl services -am test` -> Tests run: 183, 0 failures, BUILD SUCCESS.

## Self-review
- No verify/captor/fakes; Arrange/Act/Assert; one service call in Act (the expiresAt test calls three DTO getters, not a service).
- Conflicts only requested when role != STUDENT; user id only at entry. Role = tutor.getId() == user.getUserId().
- Pending-series filter uses OffsetDateTime.now(); tests use 2020-03 for determinism.

## Concerns
- Expiry constant moved to model (see above).
