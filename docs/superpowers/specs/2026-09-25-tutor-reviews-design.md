# Reseñas de tutores (1–5 estrellas + comentario)

Fecha: 2026-09-25
Estado: aprobado en brainstorming, listo para `writing-plans`.

## 1. Objetivo

Un alumno que tuvo una clase `CONFIRMED` con un tutor y cuyo horario ya pasó
puede dejarle **una** reseña (1–5, comentario opcional) por tutor. El promedio
se ve como estrellas en la tarjeta del listado (`/`) y el detalle completo
(lista + formulario propio) vive en el perfil del tutor (`/tutors/{id}`).

Decisiones cerradas en el brainstorming (no se re-abren sin volver a esta
skill):

- 1 reseña por **tutor** (no por clase), requiere al menos una clase
  `CONFIRMED` cuyo `time_end` ya pasó con ese tutor específico.
- Editable: volver a guardar actualiza la misma fila, no crea otra.
- Comentario opcional, hasta 1000 caracteres.
- El puntaje se **muestra**, no entra en el filtro ni el orden de búsqueda
  (posible extensión futura, fuera de este alcance).
- Cancelar (= borrar) una clase que ya pasó queda bloqueado como parte de esta
  feature — hoy es posible y borra la evidencia de que la clase existió.
- El registro de "esta clase se dio" es interno: no se muestra un contador de
  clases dictadas en esta iteración.

## 2. Datos

### 2.1 `schema.sql` (agregar, idempotente, al final de las tablas existentes)

```sql
-- H8.1: registro liviano de que una clase CONFIRMED efectivamente pasó.
-- Vive aparte de reservations a propósito: sobrevive a que la reserva se
-- cancele/borre después de dictada, que es lo que habilita reseñar sin
-- depender de que la fila de reservations siga existiendo.
CREATE TABLE IF NOT EXISTS class_records (
    reservation_id BIGINT PRIMARY KEY,
    tutor_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    time_end TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_class_records_student_tutor
    ON class_records (student_id, tutor_id);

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

CREATE INDEX IF NOT EXISTS idx_reviews_tutor_updated
    ON reviews (tutor_id, updated_at DESC);
```

### 2.2 `migration-007-class-records-backfill.sql` (archivo separado, no corre en el arranque)

Copia a `class_records` las reservas `CONFIRMED` con `time_end` pasado que ya
existan al momento de desplegar esta iteración, para no dejar a los alumnos
con clases viejas sin poder reseñar:

```sql
INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end)
SELECT r.reservation_id, r.tutor_id, r.student_id, r.time_end
FROM reservations r
WHERE r.state = 'CONFIRMED' AND r.time_end < now()
ON CONFLICT (reservation_id) DO NOTHING;
```

(Correr a mano contra Postgres al desplegar; no aplica a los tests, que
arrancan de un schema vacío.)

### 2.3 Sin upsert

Postgres aborta la transacción entera si un statement falla; encadenar
`UPDATE` fallido → `INSERT`, o al revés, sobre la misma conexión rompe en
producción aunque pase en HSQLDB. `MERGE` depende de una versión de Postgres
que no confirmamos que tenga el servidor de la cátedra. Se resuelve con dos
métodos explícitos en `ReviewDao` (`create`, `update`) y el service decide cuál
llamar según si ya existe una reseña — un solo `SELECT` antes, no una carrera:
la única carrera real (dos submits simultáneos del mismo alumno) la corta el
`UNIQUE`, traducido a `ReviewAlreadyExistsException` en el `create`.

## 3. Model (`model`, sin dependencias de Spring)

- `Review`: `reviewId`, `tutorId`, `student` (`User`, autor completo — la vista
  necesita nombre), `rating` (`int`), `comment` (`String`, nullable),
  `createdAt`, `updatedAt` (`OffsetDateTime`). `equals`/`hashCode` por
  `reviewId`.
- `RatingSummary`: `average` (`BigDecimal`, `null` si `count == 0`), `count`
  (`int`). `getRoundedStars()` → `int` 0–5, `average` redondeado
  (`RoundingMode.HALF_UP`), 0 si `count == 0`. Este método es el único lugar
  que decide cuántas estrellas llenas pinta la vista — la vista no hace
  aritmética.
- `Tutor`: nuevo campo `RatingSummary rating` (default vacío en el builder),
  getter `getRating()`.
- Excepciones (`model/exceptions`): `ReviewNotAllowedException(studentId,
  tutorId)` (nunca hubo clase confirmada pasada con ese tutor),
  `ReviewAlreadyExistsException` (carrera en `create`), `ReservationAlreadyPastException(reservationId)`
  (intento de cancelar algo cuyo `time_end` ya pasó).

## 4. Persistencia

- **`class_records`**: dueño es `ReservationDao`/`ReservationJdbcDao` (misma
  tabla de negocio, mismo agregado que `reservations`; no es una tabla puente
  con dueño propio). Métodos nuevos: `recordClass(reservationId, tutorId,
  studentId, timeEnd)` (`INSERT`), `deleteClassRecordIfUpcoming(reservationId,
  now)` (`DELETE ... WHERE reservation_id=:id AND time_end > :now`, sin
  efecto si ya pasó), `hasCompletedClass(studentId, tutorId, now)` (`EXISTS
  ... WHERE time_end <= :now`).
- **`reviews`**: dueño único `ReviewJdbcDao` (nueva clase,
  `persistence`/`persistence-contracts`). `create`, `update` (por
  `tutor_id`+`student_id`), `findByTutorAndStudent`, `findByTutor(page,
  pageSize)` con **1+1 queries** (ids ordenados por `updated_at DESC` +
  `WHERE review_id IN (:ids)` con `JOIN users` para el autor — completa la
  propia entidad, permitido), `countByTutor`, `getSummaries(List<Long>
  tutorIds)` → `Map<Long, RatingSummary>` con un solo `GROUP BY tutor_id`
  (nunca N+1 aunque la página tenga 20 tutores).
- `RowMapper<Review>` compartido entre `findByTutorAndStudent` y
  `findByTutor`, `private static final`.

## 5. Services

- **`ReservationService`** (contrato + impl):
  - `confirmReservation`: en la transición real `PENDING → CONFIRMED` (donde
    hoy dispara el mail), además `reservationDao.recordClass(...)`. Mismo
    `@Transactional`, sin service nuevo del que depender.
  - `cancelByTutor`/`cancelByStudent`: primero valida `time_end` futuro —
    si ya pasó, `ReservationAlreadyPastException` **antes** de tocar nada
    (ni DAO ni mail). Si estaba `CONFIRMED` y era futura, además
    `reservationDao.deleteClassRecordIfUpcoming(...)` (no-op si por algún
    borde ya no correspondía).
  - Nuevo método de solo lectura: `hasCompletedClassWith(studentId,
    tutorId)` → delega a `reservationDao.hasCompletedClass(..., now)`.
- **`ReviewService`** (contrato + impl nuevos, `service-contracts`/`services`):
  depende de `ReviewDao` + `ReservationService` (no al revés — así no hay
  ciclo: `Reservation → Review` es la única flecha nueva).
  - `saveReview(long studentId, long tutorId, int rating, String comment)`
    `@Transactional`: si `!reservationService.hasCompletedClassWith(...)` →
    `ReviewNotAllowedException`. Si no hay reseña previa (`findByTutorAndStudent`)
    → `create` (o `ReviewAlreadyExistsException` si el `UNIQUE` salta). Si
    hay → `update`.
  - `findOwnReview(studentId, tutorId)` → `Optional<Review>`, para precargar
    el formulario en modo edición.
  - `getReviews(tutorId, page, pageSize)` → `Page<Review>`.
  - `getSummary(tutorId)` / `getSummaries(tutorIds)` → usado por
    `TutorService` para completar `Tutor.rating` sin que `TutorService`
    dependa de `ReviewDao` directamente (composición en el service, como
    exige CLAUDE.md para datos de tabla ajena).
- **`TutorService`**: `search` y `getPublishedById` piden los ids de la
  página/tutor ya armada y llaman `reviewService.getSummaries(ids)` /
  `getSummary(id)` antes de devolver, seteando `Tutor.rating` vía
  `toBuilder()`. Una query extra por listado (agrupada, no por tutor).
- Sin mail nuevo en esta iteración.

## 6. Web

- **Forms** (`webapp/form`): `ReviewForm` — `rating` (`@NotNull @Min(1)
  @Max(5)` — `Integer`, no `int`, para que ausente dé `NotNull` y no `0`),
  `comment` (`@Size(max = 1000)`, sin `@NotBlank`: opcional).
- **`TutorDetailView`**: agrega `reviewForm` (propio, precargado si
  `findOwnReview` devuelve algo), `reviews` (`Page<Review>`), `ratingSummary`,
  `canReview` (`boolean`, solo si autenticado y `hasCompletedClassWith`).
  Una llamada más a `ReviewService`, mismo patrón que ya usa (junta
  varias llamadas de service en un solo lugar para la vista).
- **`TutorController`**: nuevo `@PostMapping("/tutors/{id}/review")`
  (`@Valid @ModelAttribute ReviewForm`, `BindingResult`, `@AuthenticationPrincipal`/
  `currentUser` para el `studentId` — **nunca** un id del form o del path para
  el autor). Errores de validación → re-renderiza el detalle con los errores
  en el mismo bloque (mismo patrón que el modal de reserva: se vuelve a armar
  la vista completa vía `TutorDetailView`, no solo el fragmento). Sin chequeo
  de rol manual: `saveReview` ya lanza `ReviewNotAllowedException` si no
  corresponde, mapeada por `GlobalExceptionHandler` a un mensaje propio, sin
  tocar `WebAuthConfig` (la regla por defecto `anyRequest().authenticated()`
  ya cubre el POST; no hace falta un rol especial porque la elegibilidad real
  es de negocio, no de autorización — y un tutor no puede reseñarse a sí
  mismo porque no puede reservarse a sí mismo).
- **`ReservationController`**: sin rutas nuevas; `GlobalExceptionHandler`
  suma dos handlers, mismo patrón que los existentes (`@ResponseStatus(BAD_REQUEST)`,
  método vacío, el mensaje sale del `messages.properties` por el nombre de la
  excepción, no del texto de la excepción en sí):
  - `ReservationAlreadyPastException` → **400** (cancelar algo que ya pasó).
  - `ReviewAlreadyExistsException` → **400** (la carrera de 2.3: dos submits
    simultáneos del mismo alumno sobre el mismo tutor; de las dos, una gana el
    `create` y la otra recibe este 400 en vez de duplicar la fila o un 500).
  `ReviewNotAllowedException` también suma su propio handler, mismo patrón.
- **`classesList.tag`**: sin botón de reseña (decidido: se reseña en el
  perfil del tutor, no desde "Mis clases"). El botón "Cancelar" en una fila
  cuya clase ya pasó deja de renderizarse (mismo criterio que hoy separa
  `PENDING`/`CONFIRMED`).

## 7. Vistas / CSS (según brainstorming visual, aprobado)

- **`tutorCard.tag`** y **`tutores.jsp`**: en `paw-tutor-card-foot-compact`,
  la línea de modalidad pasa a dos renglones cuando hay rating: modalidad
  arriba, `★★★★☆ 4.3 (12)` abajo, mismo bloque (layout B). Sin rating
  (`count == 0`): el renglón de estrellas no se imprime, el layout no salta.
- **`tutor-detail.jsp`**: nueva `paw-detail-section` "Reseñas de alumnos"
  después de "Sobre mí", antes del panel de agenda. Adentro: título +
  resumen (`4.3 ★★★★☆ (12 reseñas)`), el formulario propio (`Tu reseña` /
  `Editar tu reseña`, panel `rgba(244,241,234,.14)` con borde translúcido) y
  debajo la lista, cada reseña un panel `rgba(244,241,234,.08)` (layout C).
  Sin reseña propia y no elegible: el bloque del formulario no se imprime,
  solo el resumen + lista (o nada si `count == 0` tampoco hay resumen).
- **`ui:ratingStars`** (tag nuevo): recibe `RatingSummary`, hace
  `c:forEach begin="1" end="5"` comparando contra `getRoundedStars()`
  (★ lleno / ☆ vacío vía CSS `color`, no dos glifos distintos en el
  markup — más simple de mantener) + `<c:if test="${summary.count > 0}">`
  para el numérico y la cantidad. Se usa igual en la tarjeta y en el detalle.
- **CSS nuevo en `components.css`**: `.paw-rating`, `.paw-rating-star`
  (`.filled`), `.paw-review-card` (translúcida, variantes de `.card-inteal`
  del mockup), `.paw-review-form` (variante `.mock-form-inteal`). Reusa
  variables existentes (`--paw-gold`, `--paw-cream`, `--paw-teal`), ninguna
  nueva.
- Fuentes: nada nuevo, `pageHead.tag` ya carga Archivo/Instrument
  Serif/JetBrains Mono.

## 8. i18n

Claves nuevas en `messages.properties` + `messages_en.properties` (los dos
bundles, mismo commit): título de la sección, label de "Tu reseña"/"Editar tu
reseña", placeholder del comentario, hint de 1000 caracteres, botón "Guardar
reseña", texto "N reseñas"/"sin reseñas todavía", errores de
`NotNull.rating`/`Size.comment`, mensaje de `ReviewNotAllowedException` y de
`ReservationAlreadyPastException`.

## 9. Tests (TDD — se escriben antes de la implementación)

### Persistencia

- `ReviewJdbcDaoTest`: `create` inserta y es recuperable por
  `findByTutorAndStudent`; `update` cambia `rating`/`comment`/`updated_at` de
  una fila ya insertada por SQL directo; `findByTutor` pagina 1+1 y ordena por
  `updated_at DESC`; `countByTutor`; `getSummaries` agrupa bien (tutor con 0
  reseñas no aparece en el mapa); segundo `INSERT` con mismo
  `(tutor_id, student_id)` insertado por SQL directo → el `create` real tira
  la excepción de integridad esperada.
- Extensión de `ReservationJdbcDaoTest` para `class_records`: `recordClass`
  inserta; `hasCompletedClass` con filas insertadas por SQL directo con
  `time_end` fijo (pasado por 1s → true; futuro por 1s → false; exactamente
  ahora → true); `deleteClassRecordIfUpcoming` borra solo la fila futura, la
  pasada queda intacta.

### Services (unit, Mockito, sin `verify`, AAA)

- `ReviewServiceImplTest`: `saveReview` elegible sin reseña previa → crea (el
  mock de `reservationService.hasCompletedClassWith` devuelve `true`, el de
  `findByTutorAndStudent` `Optional.empty()`); elegible con reseña previa →
  actualiza; no elegible → `ReviewNotAllowedException`, sin stub en el DAO (si
  el código lo llamara igual, el mock sin stub rompe la aserción del valor
  devuelto, no hace falta `verify` para que el test falle si el código está
  mal).
- `TutorServiceImplTest`: `search`/`getPublishedById` devuelven un `Tutor`
  cuyo `getRating()` es el que el mock de `reviewService.getSummaries`/
  `getSummary` devolvió.
- **Explícitamente fuera de lo automatizable**: que `confirmReservation`
  llame a `recordClass`, y que `cancelBy*` llame a `deleteClassRecordIfUpcoming`,
  no se puede afirmar con un test de `ReservationServiceImplTest` sin
  `Mockito.verify()` (prohibido — es un efecto de borde que no cambia el
  valor que el método devuelve). Cubierto por los tests de DAO de arriba (la
  lógica en sí) + el guión manual de abajo.

### Manual, en Chrome (Claude in Chrome), antes de dar la feature por cerrada

1. Tutor sin reseñas: la tarjeta no muestra estrellas, el perfil no muestra
   el bloque de resumen.
2. Logueado sin ninguna clase con ese tutor: no aparece "Tu reseña".
3. Con clase `PENDING` pasada (nunca confirmada): no aparece.
4. Con clase `CONFIRMED` futura: no aparece.
5. Con clase `CONFIRMED` pasada: aparece, guardo 4★ + comentario, refresco,
   veo mi reseña en la lista y el promedio de la tarjeta actualizado.
6. Vuelvo a entrar: el formulario dice "Editar tu reseña", precargado; cambio
   a 5★, guardo, sigue habiendo **una sola** fila (no duplica).
7. Comentario con `<script>alert(1)</script>`: se ve como texto, no ejecuta.
8. Intento cancelar esa clase ya pasada (desde "Mis clases", si el botón
   llegara a estar): bloqueado, mensaje propio, no 500. El botón de cancelar
   no debería ni renderizarse ahí.
9. Cancelo una clase `CONFIRMED` **futura** con ese mismo tutor (una segunda
   clase, sin reseña asociada todavía): no rompe nada, mi reseña ya guardada
   sigue estando.
10. Listado (`/`): estrellas solo en los tutores con reseñas, layout no
    salta entre los que tienen y no tienen.

## 10. Fuera de alcance (explícito)

- Ordenar/filtrar el listado por puntaje.
- Mostrar cantidad de clases dictadas al público.
- Mail al recibir una reseña.
- Reportar/moderar reseñas, borrado por un tercero.
- `CSRF` sigue deshabilitado globalmente (`WebAuthConfig.csrf().disable()`) —
  gap preexistente, no lo introduce ni lo arregla esta feature.

## 11. Grafo de dependencias resultante (sin ciclos)

```
ReviewService  → ReviewDao, ReservationService
ReservationService → ReservationDao (class_records incluido)
TutorService   → TutorDao, UserService, NeighborhoodService, ReviewService
```

Ninguna flecha vuelve hacia atrás: `ReviewService` nunca depende de
`TutorService`.
