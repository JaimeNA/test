# Calendario unificado de clases — diseño

## Intención

Hoy un usuario que es estudiante y tutor a la vez ve sus clases en `/classes`, en dos tabs con listas paginadas.
Quiere una sola vista tipo Google Calendar donde ver todo junto, entender de un vistazo qué clases tiene
(como alumno o como tutor, confirmadas o por confirmar, únicas o semanales) y resolver desde ahí lo que hoy
resuelve en `/classes`. Es una vista nueva; `/classes` no se toca.

## Objetivos

- Página `/calendar`, accesible desde un ícono de calendario en el navbar, al lado de la campana de notificaciones.
- Un mes completo por vez. Hacer scroll cambia de mes entero (julio completo → agosto completo), con snap por mes;
  no es un scroll continuo. Se puede ir hacia el pasado y el futuro sin límite.
- Cada clase es una card dentro del día. La card lleva la bandera del idioma a la izquierda y el nombre de la contraparte
  y el horario. Hacer click abre una ventana de información a la derecha de la card.
- Las seis combinaciones que importan se distinguen a simple vista:
  - Rol: color. Alumno naranja (`--paw-orange`), tutor teal (`--paw-teal`).
  - Confirmada o por confirmar: confirmada = relleno sólido; por confirmar = relleno tenue con borde punteado del color pleno.
  - Única o semanal: la semanal se dibuja como cartas apiladas (sombra escalonada del mismo color). Elegido por la persona entre cuatro alternativas.
- Las clases semanales aparecen siempre, en todos los meses hacia adelante y hacia atrás desde su primera fecha. No tienen fecha de fin.
- Alto de la card proporcional a la duración de la clase. El máximo de una clase es 3 h (`ReservationForm.MAX_HOURS`), así que ninguna card es enorme; hay un alto mínimo para que se lea el texto de las de 30 min.
- Las clases pasadas se muestran. Sin botón de cancelar; sí "Ver perfil", y "Dejar reseña" si es del lado alumno y fue confirmada.
- Un mes sin clases se muestra vacío, sin aviso ni botón.
- Las horas se dibujan en la zona horaria del usuario (el `ZoneId` del request, como el resto de la app).
- Filtro por estado (todas / por confirmar / confirmadas), como el del lado tutor en `/classes`, y filtro por rol (todas / sólo como tutor / sólo como alumno). Los dos combinables, en un único `<form method="get">` (`state`, `role`), y ambos se conservan al cambiar de mes y al volver de una acción. Ambos son enums tipados; un valor inválido es un 400. Se aplican en SQL, no en Java.
- Todo en español e inglés.

## Ventana de información (elegida: variante "C", compacta)

Ancho fijo ~262 px, se abre a la derecha de la card (a la izquierda si no entra en la pantalla). Contenido, de arriba abajo:
1. Avatar, nombre de la contraparte, bandera, idioma, y si es semanal el día y hora.
2. Una línea con precio × horas y estado ("vence en N h" si está por confirmar; 48 h desde `createdAt`, constante `PENDING_EXPIRATION_HOURS`).
3. Si es una semanal por confirmar del lado tutor y choca con reservas únicas pendientes: aviso con las fechas del conflicto (hoy `getPendingConflictsForTutor`).
4. Una fila de botones iguales, a ancho completo:
   - Tutor, por confirmar: Aceptar, Rechazar.
   - Tutor, confirmada y futura: Cancelar.
   - Tutor, terminada: sin botones (los datos de contacto alcanzan).
   - Alumno, futura (por confirmar o confirmada): Cancelar, Perfil.
   - Alumno, confirmada y terminada: Dejar reseña, Perfil.
   - "Perfil" lleva a `/tutors/{id}` y sólo existe del lado alumno: el estudiante no tiene página pública (igual que hoy en `/classes`), así que del lado tutor el botón no se muestra.
5. Los datos de contacto de la contraparte se muestran donde hoy se muestran (clases confirmadas), en versión compacta.

Cancelar y rechazar piden confirmación (`data-confirm-message`), como en `/classes`. Cancelar una semanal cancela la serie completa y la confirmación lo dice.

## No-objetivos

- Crear clases desde el calendario.
- Cancelar o mover una sola ocurrencia de una semanal (requeriría excepciones y una migración).
- Vistas de semana o día, arrastrar, editar.
- Notificaciones nuevas o cambios en los mails.

## Anti-objetivos

- Que la lógica de qué fechas ocupa una semanal viva en JavaScript o en la JSP.
- Que una acción sea posible sólo por tener el botón visible: la protección es la de los endpoints existentes.
- Traer todas las reservas del usuario y filtrar en Java.

## Restricciones y decisiones técnicas (de AGENTS.md)

- La expansión de semanales a fechas concretas es lógica de dominio: vive en un service, dentro de una transacción de sólo lectura,
  y se testea con tests unitarios (Mockito). El JS sólo maneja el snap de mes y pide el mes vecino; no sabe de semanales.
- El mes se pide al servidor como HTML (JSP o fragmento JSP), no como JSON ni como un protocolo propio.
  `GET /calendar?month=YYYY-MM[&state=...]` devuelve la página; el cambio de mes por scroll reemplaza el contenido con el HTML del mes vecino.
  `month` y `state` son parámetros tipados (`YearMonth`, enum); un valor inválido es un 400, no un 500.
- Un service nuevo (por ejemplo `CalendarService`) compone `ReservationService` y `RecurringReservationService`. No usa DAOs ajenos.
  Devuelve un objeto de dominio del mes (por ejemplo `CalendarMonthDTO` con entradas). Una entrada representa una ocurrencia
  (una reserva única o una fecha de una semanal), con su rol, no copia entidad por campo.
- Cada DAO suma una query por rango de fechas del usuario (en ambos roles), con `WHERE` y JOINs a las tablas que completan la entidad, sin N+1. Las reservas del mes por rango; las semanales activas cuyo `firstClassDate` es anterior o igual al fin del mes.
- Los instantes son `OffsetDateTime`. Una semanal guarda día de semana, `LocalTime` y `firstClassDate` **en UTC** (así la guarda hoy `bookRecurringClass`). Se expande ocurrencia por ocurrencia en UTC, con el mismo `WeeklyTimeRange.startOn/endOn(date, UTC)` que usa `getEffectiveRecurringBookedGrid`, y recién después se pasa a la zona del usuario. Como el instante es fijo en UTC, un cambio de horario de verano no mueve la clase, y una clase cerca de medianoche cae en el día correcto para quien la ve.
- Sólo existen reservas `PENDING` y `CONFIRMED`: cancelar o rechazar borra la fila, así que no hay estados cancelados que mostrar.
- Seguridad: `GET /calendar` y el fragmento del mes con la regla `VERIFIED`, igual que `/classes`, en `WebAuthConfig`. Las acciones usan los POST existentes (`/reservations/{id}/confirm|cancel-tutor|cancel-student`, y sus equivalentes `recurring-reservations`), que ya llevan `@PreAuthorize` con `PawPermissionEvaluator`.
- Después de una acción, hoy esos controllers redirigen a `/classes?tab=...`. Cuando la acción se hizo desde el calendario, debe volver al mismo mes del calendario. El destino viaja como parámetro tipado (un enum de destinos + el `YearMonth`), nunca como una URL libre, para no crear un open redirect.
- La vista usa `<c:out>` en todo valor dinámico, `<c:url>`/`<c:param>`, `<spring:message>` para todo texto y la taglib de seguridad. Banderas con el recurso existente (`.paw-lang-flag`, clave `language.X.flag`).
- Navbar: ícono nuevo en `navbar.tag`, al lado de `<ui:notificationBell/>`, con `aria-label` traducido, y la sección marcada como activa en `/calendar`.
- Tests: service (expansión de semanales, filtro por estado, rol de cada entrada, mes sin clases, cruces de mes) y DAO (queries por rango, con SQL directo para preparar y verificar). La web no lleva tests automatizados.

## A cargo del builder

- Cómo se dibuja el mes: grilla de semanas (estilo Google) con cards apiladas dentro del día, cuyo alto crece con la duración (mi supuesto: una escala fija en px por media hora, con tope en 3 h). Si la grilla de mes no admite alto proporcional con claridad, proponer la alternativa mínima.
- Mecánica concreta del snap por mes y de la carga del mes vecino (por ejemplo, carga anticipada del mes siguiente y anterior), y su comportamiento sin JavaScript.
- Nombres finales de clases, claves de i18n y CSS (con el prefijo `paw-`).

## Supuestos míos (revisar)

- Cancelar una semanal cancela la serie completa. Es lo que hace hoy `/classes`.
- La grilla de mes con cards de alto proporcional (arriba).
- En pantallas angostas el calendario se desplaza horizontalmente; no hay una vista de agenda aparte.
- Sin botón "Perfil" del lado tutor (no hay página pública del alumno); no se crea una.
- Una semanal confirmada se dibuja desde su `firstClassDate` (no se guarda cuándo se confirmó). Una semanal por confirmar sólo dibuja sus ocurrencias futuras: las pasadas de una serie que nunca se aceptó no son clases.
- "Dejar reseña" en una ocurrencia pasada de una semanal confirmada lleva a `/tutors/{id}#reviews`. La reseña es por par alumno-tutor y esa página vuelve a verificar la regla, como hoy.
- No hay lógica de ocultar ocurrencias por choques: dos reservas que se solapan nunca llegan a estar confirmadas a la vez (se chequea al reservar), y el choque entre pendientes ya lo cubre el aviso de conflicto de la ventana de información. Se dibujan todas.
- Los POST existentes (`ReservationController`) se modifican para aceptar un retorno tipado (`month` + `state` + `role`, validados como `YearMonth` y enums): si viene `month` vuelven al calendario con esos filtros, y si no, a `/classes?tab=...` como hoy.
- El mes vecino se pide en un path aparte, `GET /calendar/month?month=...&state=...`, con la misma regla `VERIFIED`. Sin JavaScript, anterior/siguiente son links comunes a `/calendar?month=...`.
