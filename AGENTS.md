# Parla — arquitectura y criterios de desarrollo

Este archivo explica cómo está construida la aplicación y **por qué**. No es un checklist: cada sección
describe la responsabilidad de un componente y el problema que resuelve cada decisión, para que un caso
que no esté escrito acá se pueda resolver razonando desde esa responsabilidad. Las consecuencias
concretas que aparecen en cada sección se derivan de su razón: si en un caso puntual la razón no aplica,
la consecuencia tampoco.

Es el único archivo de contexto para agentes del repositorio; no se mantienen copias por herramienta. Se
mantiene corto y atemporal: arquitectura, criterios y decisiones técnicas, no árboles de archivos, schema
de la base ni lógica de producto. Si una decisión técnica cambia, se actualiza en el mismo commit.

## Principios generales

- **Todo código se entiende antes de mergearse**, lo haya escrito una persona o un agente. El equipo es
  quien lo mantiene, lo debuggea y lo extiende: lo que nadie puede explicar no se puede revisar ni
  arreglar cuando falla.
- **Antes de corregir algo, identificar qué problema concreto tiene.** Una regla aplicada sin su razón
  produce código peor: indirecciones, DTOs o métodos que existen sólo para cumplir una métrica (cantidad
  de llamadas, cantidad de queries) y no resuelven nada. Si no hay un problema concreto, no hay nada que
  corregir.
- **Los defectos se corrigen por patrón, no por instancia.** Un N+1, un valor sin escapar o una regla de
  acceso faltante casi nunca son únicos: cuando aparece uno, se busca el mismo patrón en todo el repo.
- **El código existente no es precedente.** Lo que contradice este documento es deuda, no un ejemplo a
  copiar; se corrige al tocar ese código.

## Etapa actual

ETAPA ACTUAL: SPA+REST (Entrega Final)

La aplicación está migrando de Spring MVC + JSP a una API REST con una SPA, sin perder funcionalidad ni
datos. Este documento describe el destino. En `webapp` todavía quedan controllers de Spring MVC, forms de
pantalla y JSP: son legado en retirada.

- No se les agrega nada, y una vista se borra, con su controller, cuando su reemplazo está verificado. Dos
  implementaciones de la misma pantalla son dos lugares donde corregir cada bug.
- Mientras existan conviven con la API bajo paths distintos, y siguen siendo seguras: todo valor dinámico
  de una JSP se escapa con `<c:out>`, y sus reglas de acceso no se tocan.
- **La entrega no contiene ninguno**: ni controllers ni vistas de Spring, ni `DispatcherServlet`, tampoco
  para las páginas de error. El enunciado lo prohíbe, y no cumplirlo desaprueba.
- `model`, `services` y `persistence` sólo cambian si la API necesita algo que no existe, y entonces se agrega
  en la capa que le corresponde, no en el recurso.

Esta sección se borra al terminar la migración.

Esquema migracion hacia API REST: 

| Hoy | REST |
|---|---|
| `GET /` | `GET /tutors{?…}` |
| `GET /?favorites=true` / `?forYou=true` | `GET /tutors?favoritedBy={id}` / `?suggestedFor={id}` |
| `GET /assistant?language=` | `GET /tutors?language=…&pref…&excludeUser={id}&sort=affinity&pageSize=3` |
| `GET /tutors/{id}` (`?week`, `?page`) | `GET /tutors/{id}`, `/tutors/{id}/slots{?from,to}`, `/reviews?tutor={id}&notReportedBy={uid}` |
| `GET /tutors/{id}/certificates/{lang}` | `GET /certificates?tutor=...&language=...` |
| `GET /images/{id}` | `GET /images/{id}` |
| `POST /login`, `/logout`, remember-me | `Authorization: Basic` → `Access-Token`/`Refresh-Token`; logout = descartar |
| `POST /register` | `POST /users` (+ `POST /images`, `PATCH /users/{id}`) |
| `GET /verify-email?token=` | Se agrega el OTP al basic |
| `POST /send-verification-email` | Realizar un login por detrás que, con la nueva implementación, enviaría automáticamente un mail con un nuevo código al usuario. Sotuyo sugirió no utilizar un endpoint para esto sino hacerlo automáticamente cada vez que el usuario se loguea sin estar verificado. |
| `POST /forgot-password` | /api/users/token no es un recurso valido. Por la forma que se interpreta REST esto identifica el usuario de id "token". Lo mismo PATCH password. Respondo mas facil el reestablecimiento de contraseña, que es haciendo un PATCH al user (/users/{id}) a su contraseña teniendo un ID. Ahora, como obtener el ID y/o token valido? Aca es cuando la forma mas RESTful es utilizando un POST a /users con otro contenido. /tokens o algun recurso similar no es valido ya que no es tecnicamente un recurso, sino un mecanismo de autenticacion. La forma mas RESTful es /users con un Content-Type: application/vnd..vannandgo.api.v1.recovery+json que le envia solo el email a reestablecer. El email entonces le puede enviar un token de reestablecimiento (generalmente podes embeber el JWT al link de validacion como un query param) y de ahi ya podes decodear el token para hacer reestablecimiento de contraseña (puede tener adentro un link a tu usuario) + usar el token como el Authorization. Recuerden que password es un campo individual de users/{id}, no un recurso de users/{id}. Haciendo un PATCH a /users/{id}/password no tiene sentido semantico,  sino que deberian patchear el Content-Type de /users/{id} con el campo de password. Para este caso pueden devolver ya automaticamente 200 con el nuevo usuario. |
| `GET/POST /reset-password` | Si estás autenticado. Podes parchear user.password a vacío y que eso emita un token. Si no estás autenticado. Crear un POST al URI del recurso con un mediatype especial.  |
| `GET/POST /profile` | `GET/PATCH /users/{id}` |
| `POST /profile/password` | Va con lo de reser-password mencionado mas arriba: Si estás autenticado. Podes parchear user.password a vacío y que eso emita un token. |
| `GET/POST /profile/notifications` | `GET/PUT /users/{id}` con mimetype |
| `POST /new-tutor` | `PUT /tutors/{id}` (borrador) → languages, availability, images, certificates → `PATCH {"published":true}` |
| `POST /tutor/profile/edit` | `PUT /tutors/{id}` |
| `POST /tutor/profile/pause\|resume` | `PATCH /tutors/{id} {"published":…}` |
| `POST /tutors/{id}/delete` | `DELETE /tutors/{id}` |
| `POST /tutors/{id}/favorite\|unfavorite` | Esta mal `PUT\|DELETE /users/{uid}/favorites/{tutorId}`. Es muy importante que todos los paths sean URN, es decir, no puede la misma entidad estar disponible en multiples lugares, debe ser unica. Ejemplo: Esta mal tener que buscar los libros favoritos de un usuario con users/23/favorites, lo que hay que hacer es buscar los libros a books y usar query params para filtrar: GET /books?favoritedBy={userId}. |
| `POST /tutors/{id}/review` | `POST /reviews` / `PUT /reviews/{id}` |
| `POST /tutors/{id}/reviews/{rid}/report` | `PUT /reviews/{id}/reports/{id}` |
| `POST /admin/reviews/{id}/delete` (y el duplicado bajo `/tutors`) | `DELETE /reviews/{id}` |
| `POST /tutors/{id}/reserve` | `POST /reservations` o `POST /recurring-reservations` |
| `POST /reservations/{id}/confirm\|cancel-tutor\|cancel-student\|class-info` | `PATCH /reservations/{id}` |
| `POST /recurring-reservations/{id}/…` | `PATCH /recurring-reservations/{id}` |
| `GET /classes`, `/calendar`, `/calendar/month` | `GET /reservations?…`, `/recurring-reservations?…`, `/occurrences?…` |
| `POST /notifications/{id}/open` | `PATCH /notifications/{id} {"read":true}` + seguir `links.subject` |
| `POST /notifications/read-all` | NO: `PUT /users/{id}/notification-state`, ir de a uno si hace falta(chequear) |
| `GET /admin?tab=reports` | `GET /reviews?reported=true&sort=-lastReportedAt` + `/reviews/{id}/reports` |
| `POST /admin/reports/{id}/dismiss` | `DELETE /reviews/{id}/reports/{id}` |
| `GET /admin?tab=certificates` | `GET /certificates?status=PENDING` |
| `POST /admin/certificates/{id}/verify\|reject` | `PATCH /certificates/{id}` / `DELETE /certificates/{id}` (`If-Match`) |
| `GET /admin?tab=admins`, `POST /admin/admins` | `GET /users?role=ADMIN`, `GET /users?email=` + `PUT /users/{id}/roles` |
| catálogos inyectados en vistas | `GET /languages`, `/levels`, `/categories`, `/neighborhoods`, `/modalities`, `/time-bands`, `/timezones`, `/locales` |
| `/400`…`/500`, `/not-verified`, `/verification-status` | `problem+json` |

## La aplicación y su stack

Parla es una aplicación web para reservar clases con tutores de idiomas; un mismo usuario puede ser
estudiante y tutor a la vez.

- **Java 21**, arquitectura en capas según **DDD**, inyección de dependencias con **Spring**.
- API: **REST** con **Jersey** (JAX-RS), cuyos recursos son beans de Spring, y **Spring Security**.
- Frontend: una **single page application** en **React** con **TypeScript**, en su propio módulo, que sólo habla
  con esa API. Se compila con **Vite**, navega con **React Router** y se testea con **Vitest**.
- Persistencia: **JPA/Hibernate** sobre **PostgreSQL**. **Thymeleaf** sólo para los templates de mail.
- Build: **Maven** multi-módulo. `mvn clean package` compila también el frontend y produce un único WAR que,
  deployado contra una base vacía con permisos, crea sus tablas y funciona.

Todo el stack usa el namespace `javax.*` (Spring 5, Servlet 4, Hibernate 5), así que Jersey es 2.x (2.43,
con `jersey-spring5`): desde la 3 usa `jakarta.*`, que no se integra con el resto.

El stack es una decisión fija: no se introducen frameworks alternativos (Spring Boot, vistas renderizadas en
el servidor) sin una decisión explícita del equipo, porque todas las convenciones de este documento
lo asumen. Vite interviene sólo al compilar: en producción no corre ningún servidor de Node, y el WAR sirve la
API y los archivos del build.

Hay capacidades transversales que todo cambio tiene que preservar, cada una explicada en su sección:
niveles de acceso por roles, la app entera en dos idiomas, logging por niveles, mails transaccionales en
el idioma del destinatario, búsqueda con filtros combinables paginada en SQL, y upload y servido de
imágenes.

## Idioma del código

Todo lo que es código está en inglés: clases, métodos, variables, constantes, paquetes, tablas y
columnas, paths de URL, parámetros de request y campos JSON (`/tutors`, `?query=`), branches, commits y PRs.
También los comentarios y el Javadoc; un archivo no mezcla idiomas y no hay spanglish
(`getTutorDisponibilidad`). Es el idioma del framework, de las librerías y de su documentación: con un
único idioma cada concepto tiene un solo nombre, y nadie tiene que adivinar cómo se llama algo.

El texto que ve el usuario no vive en el código sino en los catálogos de i18n (ver Internacionalización).
Sus claves son identificadores, en inglés (`tutor.search.title`). Lo que todavía está en español se migra
al tocar el archivo.

## Capas y módulos

```
model                       → javax.persistence-api (sólo las anotaciones)
 ├─ persistence-contracts   → model
 │   └─ persistence         → persistence-contracts, hibernate-core, spring-orm, spring-jdbc,
 │                            postgresql (runtime)
 ├─ service-contracts       → model
 │   └─ services            → service-contracts, persistence-contracts, persistence (runtime)
 └─ webapp (war)            → service-contracts, model, services (runtime), frontend (sólo su build)
frontend                    → ninguno: conoce la API por HTTP
```

- `model`: el dominio (entidades, value objects, excepciones de dominio). Los objetos sin identidad que
  sólo transportan datos entre capas (criterios, páginas, resultados compuestos) viven en `model.dto` y
  llevan el sufijo `DTO`, para distinguirlos de las entidades a simple vista. Todas las capas lo comparten,
  así que no puede arrastrar dependencias de ninguna: sin Spring, servlet, serialización ni Hibernate.
  Su única dependencia es la API de JPA, para que cada entidad lleve su mapeo como anotaciones; sin
  una implementación en el classpath son sólo metadatos, y fuera de `persistence` nadie las usa.
- `persistence-contracts` / `persistence`: interfaces de DAO / implementación JPA. Único lugar del
  proyecto donde existen SQL, JPQL y el `EntityManager`.
- `service-contracts` / `services`: la API de la aplicación. Cada método público es una operación de
  negocio completa, con sus reglas, su transacción y sus efectos.
- `webapp`: todo lo que es HTTP: recursos, representaciones, forms, validadores, `ExceptionMapper`s y
  configuración (incluida la de seguridad).
- `frontend`: la SPA. Su build se empaqueta en el WAR, así hay un solo artefacto para deployar y la API y la
  SPA comparten origen (no hace falta CORS). `webapp` lo declara con scope `provided`: así Maven lo compila
  primero, pero no mete su artefacto como una librería más del WAR; lo que se copia es el build (`dist/`).

Cada capa compila sólo contra los **contratos** de la de abajo; la implementación entra con scope
`runtime`, para que Spring la encuentre al arrancar sin que ningún código pueda depender de ella. Así la
persistencia puede cambiar de implementación sin tocar los services y, sobre todo, la web **no puede
saltearse los services**: un recurso, filtro o configuración que fuera directo a un DAO se saltearía
las transacciones, validaciones, reglas y notificaciones que viven en el service. Si un filtro o la
configuración de seguridad necesitan datos, consumen un service. Por lo mismo, `services` compila contra
`persistence-contracts`, nunca contra `persistence`.

`WebConfig` es el punto de composición: el único lugar que conoce el entorno, y por eso donde se definen
el `DataSource`, el transaction manager, el mail sender y el resto de la infraestructura (no puede vivir
en `persistence`, cuyos tests arman su propio `DataSource`). Es la única razón por la que `webapp` ve
`spring-jdbc`, `spring-orm` y la API de JPA (no Hibernate): ninguna clase de la web ejecuta SQL ni usa un
`EntityManager`. El nombre de cada paquete se corresponde con su path
en disco.

## Recursos REST (capa web)

Un recurso (una clase JAX-RS) es la fachada de la aplicación hacia HTTP. Su trabajo es traducir: recibe un
request que Jersey ya convirtió y validó, delega en los services lo que ese request necesita y **arma la
respuesta** con lo que obtuvo: el status, los headers y la representación. Es delgado porque no le
corresponde decidir nada del negocio: la lógica que viviera ahí sólo la ejecutaría ese endpoint, quedaría
fuera de la transacción del service y no la podría reutilizar otro punto de entrada (otro recurso, la tarea
programada que expira reservas).

### El contrato

La API se diseña a partir de los recursos del dominio, no de las pantallas ni de los endpoints MVC que
reemplaza. El contrato se acuerda antes de implementarlo, porque el backend y la SPA dependen de él.

- **La URI nombra un recurso y el verbo HTTP dice qué se le hace.** No hay verbos en el path
  (`/reservations/5/confirm`): confirmar una reserva es modificar su estado, y marcar un favorito es crear esa
  relación. Así el cliente, los caches y los proxies saben qué esperar de un request sin conocer la aplicación.
  No tiene excepciones: si un verbo en el path parece más cómodo o más eficiente, se modela igual como recurso.
- **Cada recurso tiene una sola URI.** Con dos (`/reservations/5` y `/tutors/3/reservations/5`) habría dos
  entradas de cache y dos reglas de acceso para lo mismo, que se desincronizan. Los demás lo enlazan.
- **Cada verbo cumple su semántica.** `GET` no modifica nada (un prefetch o un reintento no puede tener
  efectos); `PUT` y `DELETE` son idempotentes; `POST` sobre una colección crea (registrarse es
  `POST /users`) y responde `201` con `Location`. Una respuesta sin cuerpo es `204`.
- **La representación trae links** (HATEOAS): a sí misma (`self`) y a los recursos relacionados, como URIs.
  Si el cliente concatenara ids, cada cambio de URI lo rompería y tendría que repetir conocimiento que es del
  servidor.
- **A todo se llega desde la raíz de la API**, que es la única URL que el cliente conoce de antemano. La raíz
  publica los links a las colecciones y plantillas de URI (`/tutors/{id}`) para cuando el cliente sólo tiene
  un id, como al entrar directo a la página de un tutor. Un endpoint al que no se llega desde ahí obliga al
  cliente a tener su URL escrita a mano.
- **Cada representación tiene su media type propio, con versión** (`application/vnd.parla.tutor.v1+json`),
  declarado en `@Produces` y `@Consumes` y documentado. Un recurso se pide entero; si una pantalla necesita otra
  forma (un tutor resumido para un listado), es otro media type que se pide con `Accept` en la misma URI, no un
  endpoint nuevo ni un parámetro. Permite cambiar una representación sin romper a quien usa la anterior.
- **No hay endpoints por pantalla.** La página de un tutor se arma con varios requests (el tutor, su
  calendario, sus reseñas paginadas). Un endpoint que junta respuestas independientes "para que sea una sola
  llamada" acopla la API a una pantalla, y su cache vence cuando cambia cualquiera de sus partes.
- **Una colección paginada viaja en headers**: el cuerpo es la lista, `Link` lleva las páginas (`first`,
  `prev`, `next`, `last`) y `X-Total-Count` el total. Un cuerpo con datos de la página mezclaría dos recursos en
  una respuesta. Los links de paginación conservan los filtros activos.
- Los instantes viajan en ISO-8601 con offset y los enums como identificadores estables en inglés:
  traducirlos y formatearlos es trabajo de la SPA.

### Representaciones

**Nunca se serializa una entidad.** Una entidad serializada expone todo lo que tiene (el hash del password,
el mail de otro usuario), dispara la carga de sus relaciones lazy o entra en un ciclo, y convierte cada
cambio del dominio en un cambio del contrato. Cada recurso tiene su clase de representación, que elige qué
publica y agrega los links. Vive en `webapp`, porque es parte de HTTP, con un nombre que no se confunda con
los `DTO` de `model.dto`; ni los services ni el modelo la conocen.

El `OpenEntityManagerInViewFilter` mantiene abierto el `EntityManager` mientras se arma la respuesta, así que
navegar una relación lazy no falla, pero en un listado emite una query por elemento: es un N+1 sin ningún
loop a la vista. Lo que la representación necesita se trae en la query del DAO.

### Qué decide un recurso y qué no

**La cantidad de llamadas a services no es el criterio.** Un método hace las que necesite para armar su
respuesta. Lo que está mal es que tenga **lógica de negocio**, con especial cuidado en los que cambian el
estado:

- **Una acción es una operación del service.** Si crear algo implica agregarle sus partes, o si
  modificar una entidad depende de su estado actual, lo resuelve un único método del service, atómico,
  que lanza una excepción de dominio si el recurso no existe o el estado no lo permite. Repartida en el
  recurso ("primero busco, después actúo"), la regla queda en la web y la operación se parte en
  varias transacciones: si la segunda falla, la primera ya quedó commiteada.
- **Las decisiones del dominio no se toman en la web**: qué datos usa una operación, si está permitida,
  qué criterio aplica. Por ejemplo, armar el criterio de "tutores para vos" a partir de los idiomas que
  estudia el usuario es una regla del negocio: el recurso le pasa al service quién es el usuario y el
  service arma el criterio.

Tampoco le corresponde al recurso:

- **Chequear acceso** (rol, login, ownership): es de Spring Security (ver abajo).
- **Parsear, validar o normalizar inputs a mano**: JAX-RS convierte los parámetros tipados (con un
  `ParamConverter` si el tipo es propio) y Bean Validation (`@Valid` + validators propios) valida los
  cuerpos; repetirlo a mano duplica ese trabajo y produce errores inconsistentes. La normalización simple
  vive en los getters del form.
- **Decidir el status de un error** inspeccionando lo que devolvió el service: los errores son excepciones
  de dominio que los `ExceptionMapper` traducen, así cada método escribe sólo el camino feliz y el mismo
  error se responde igual en toda la API.

### Errores

Todo error tiene el mismo formato JSON, con un código estable que la SPA puede distinguir y un mensaje
traducido; uno de validación agrega el detalle por campo, para mostrarlo junto al input.

- `400`: input inválido. `401`: falta la credencial o no vale. `403`: el usuario no tiene permiso. `404`: el
  recurso no existe. `409`: el pedido es válido, pero el estado actual no lo permite (el horario ya se
  reservó, la reseña ya existe).
- Jersey responde `404` cuando un query param no se puede convertir, como si faltara el recurso; un mapper
  de `ParamException` lo lleva a `400`.
- El mapper genérico, que loguea y responde `500`, no puede tragarse un `AccessDeniedException` de Spring
  Security ni un `WebApplicationException` de JAX-RS: los dos ya tienen su propia respuesta.
- Las excepciones llevan los datos del recurso como campos propios: nunca se parsea su mensaje, ni se le
  muestra al usuario el mensaje crudo de una excepción interna (filtra detalles de implementación y no está
  traducido).

Al usuario actual lo resuelve un único componente de la web, que lee el principal: no hay casts de
`getPrincipal()` repartidos por los recursos.

## Cache HTTP

Cada respuesta declara su política: sin una, el browser inventa la suya a partir de la fecha del archivo.

- **Incondicional, para lo que nunca cambia en su URL.** Los assets del build (`/assets/`) llevan un hash del
  contenido en el nombre (`index-3f9a1c.js`), así que se sirven con un `max-age` de un año e `immutable`: una
  versión nueva tiene otro nombre (cache busting). Por eso todo archivo estático (un logo, una fuente) se importa
  desde el código, para que Vite lo procese y le ponga hash: lo que se copia tal cual (`public/`) no lo tiene y no
  se puede cachear así. Una imagen de la API también, porque una foto nueva es otro id.
- **`index.html` siempre se revalida** (`no-cache`): no lleva hash porque es la entrada, y nombra a los
  assets vigentes; cacheado dejaría al usuario en una versión vieja, pidiendo archivos que el deploy ya borró.
- **Condicional, para los recursos que cambian**: `ETag` (o `Last-Modified`) y `304` si el cliente ya tiene
  esa versión, con `Request.evaluatePreconditions` de JAX-RS.
- `Vary` nombra los headers que cambian la respuesta (`Accept`, `Accept-Language`): sin él, un cache devuelve la
  versión resumida, o la del otro idioma, a quien pidió otra cosa.
- Lo que depende de quién pregunta es `private`: un cache compartido no puede servírselo a otro usuario.
- Spring Security agrega `no-store` a toda respuesta que no fije su propio `Cache-Control`: un `ETag` sin ese
  header no sirve de nada, porque el browser no guarda la respuesta que tendría que revalidar.

## Spring Security

Spring Security responde dos preguntas: quién es el usuario (autenticación) y qué puede hacer
(autorización). Todas las decisiones de acceso viven en esa capa, en un lugar que se puede auditar: las
reglas por URL y verbo (rol, autenticado, anónimo) en `WebAuthConfig`, y el ownership de un recurso concreto
("¿esta reserva es tuya?") en `PawPermissionEvaluator`, el único componente que sabe responderlo. Si cada
recurso o service chequeara acceso por su cuenta, alcanzaría con olvidarlo en un endpoint para abrir
un agujero, y no habría forma de ver de un vistazo quién puede hacer qué.

Acceso no es lo mismo que regla de negocio: "sólo el estudiante de una reserva puede cancelarla como
estudiante" es acceso (seguridad); "una clase que ya pasó no se puede cancelar" o "sólo reseña quien tuvo
una clase completada con el tutor" son reglas del dominio (service, con su excepción).

### Autenticación sin estado

- **No hay sesión** (`SessionCreationPolicy.STATELESS`): cada request trae su credencial y se entiende solo, que
  es lo que REST pide. Ninguna respuesta manda `JSESSIONID`, tampoco la de `index.html`. Ése se sirve con un
  servlet de JSP (ver Frontend), y una JSP crea una sesión por defecto: por eso el build de Vite le agrega
  `<%@ page session="false" %>` como primera línea. Sólo en el build: el servidor de desarrollo de Vite lo
  mostraría como texto.
- **Iniciar sesión no es un endpoint**: un `/login` en la API sería un verbo. El cliente manda email y password
  con `Authorization: Basic` en un request cualquiera, y la respuesta trae dos JWT: el de acceso en
  `X-Access-Token` y el de renovación en `X-Refresh-Token`. `/login` existe sólo como ruta de la SPA.
- **El de acceso** va en cada request (`Authorization: Bearer`) y dura 5 minutos: es el que más se expone,
  y si lo roban vence enseguida. **El de renovación** dura 15 días porque casi no viaja: sólo sirve para obtener
  un par nuevo. Ante un `401` por token vencido, la SPA repite el request con él y sigue. Un usuario
  deshabilitado no puede renovar.
- Un JWT está **firmado, no cifrado**: nadie puede modificarlo sin la key, pero cualquiera que lo tenga puede leer
  lo que dice. No lleva datos sensibles.
- El JWT de acceso lleva el `self` del usuario y sus roles. Spring Security no sabe leerlo: un filtro propio
  valida la firma y el vencimiento y lo traduce al principal, y de ahí en adelante las reglas de acceso no saben
  que existe un JWT.
- **Los roles del token pueden estar viejos hasta que se renueva**, y se acepta: cuando un administrador cambia un
  rol o deshabilita una cuenta, tarda a lo sumo 5 minutos en aplicar. Si el cambio lo provoca el propio usuario
  (publicarse como tutor), la respuesta ya trae un par nuevo, porque lo va a usar enseguida.
- Cambiar o resetear el password invalida los tokens de renovación anteriores: quien lo cambia porque se lo
  robaron espera que el otro quede afuera.
- La key que firma los JWT es fuerte y externalizada, nunca en el repo ni como default: conocerla permite
  hacerse pasar por cualquier usuario.
- La SPA guarda los tokens en `localStorage` si el usuario eligió "Recordarme" y en `sessionStorage` si no, que se
  borra al cerrar la pestaña. Un script inyectado podría leerlos: es una razón más para no dejar ningún XSS.
- **Nunca viajan en una cookie.** Un sitio ajeno puede hacer que el browser mande una cookie, pero no un header:
  por eso, y sólo por eso, CSRF puede estar deshabilitado. Tampoco en la URL, que queda en logs e historiales.
- Un `<img src>` o un link no mandan el header `Authorization`. Las imágenes son públicas; un archivo protegido,
  como un certificado, lo baja el cliente HTTP de la SPA.
- Un `401` no lleva `WWW-Authenticate: Basic`: con él, el browser abre su propio diálogo de login encima de la SPA.
- Passwords con `BCryptPasswordEncoder` (hash lento y con salt: una filtración de la base no expone los
  passwords), el mismo encoder al autenticar y al crear o cambiar un password.
- Una falla de autenticación responde `401` y una de autorización `403`, en el formato de error de la API y
  nunca con un redirect: a dónde navegar lo decide la SPA. Si el login interceptó una acción, al terminar se
  vuelve a esa acción, no al home.

### Autorización

- Los roles agrupan operaciones afines, no "tipos de usuario": un usuario puede tener varios (es
  estudiante y tutor a la vez).
- Una cuenta sin verificar inicia sesión igual, pero su principal lleva sólo la autoridad `UNVERIFIED`,
  sin sus roles, y las reglas de `WebAuthConfig` deciden qué alcanza: lo público, igual que un anónimo,
  y reenviar la verificación. Restringirla desde un filtro propio sería una segunda lista de rutas, que
  diverge de la de seguridad.
- **El default es cerrado**: cada endpoint tiene su regla explícita por verbo, y lo que nadie configuró se
  rechaza (`anyRequest().denyAll()` en la API). Además cubre las diferencias entre cómo matchea Spring
  Security y cómo matchea Jersey: una barra final que una regla no contempla termina rechazada, no abierta.
- El ownership se declara con `@PreAuthorize` sobre el método del recurso. Eso funciona por un proxy, y sólo si
  la clase es un bean de Spring: instanciada por Jersey, la anotación se ignora en silencio. Que una regla
  aplica se comprueba con un request de otro usuario, que tiene que dar `403`, no leyendo la anotación.
- El service no re-chequea lo que la seguridad ya garantizó: serían dos fuentes de verdad que se
  desincronizan, y una query extra por request.
- Las acciones se autorizan contra el **usuario autenticado**, nunca contra un token en un link de mail:
  los links se reenvían y quedan en historiales y logs. Los tokens de verificación y de reset de password
  sirven sólo para eso, son de un solo uso y vencen.
- Los archivos de la SPA (todo lo que no está bajo `/api/`) se excluyen con `web.ignoring()` (ni pasan por la
  cadena de filtros), no con `permitAll()`.
- Mostrar u ocultar según el rol es UX; la protección real es la regla del endpoint.

### Flujos por mail y cuentas

- **Verificar la cuenta y resetear el password tampoco son endpoints.** El link del mail abre una ruta de la SPA,
  que manda el código de un solo uso en el `Basic`, en el lugar del password; para un reset, es el mismo request
  que establece el password nuevo. Autenticarse con el código de verificación es lo que verifica la cuenta.
  Abrir el link sólo carga la SPA, así que un antivirus o cliente de mail que lo visita no gasta el código.
- Registrarse, resetear el password y verificar la cuenta inician sesión automáticamente: la respuesta trae el
  par de tokens, y la SPA descarta los que tuviera.
- Tras un reset, la sesión que resulta es la de la cuenta dueña del token, aunque en ese browser hubiera
  otro usuario logueado: el token prueba el control de ese mail, es de un solo uso y vence, así que es el
  comportamiento esperado y no un cambio de cuenta indebido.
- Al verificar pasa lo mismo, pero con un costo que se acepta a conciencia: entrar al link prueba el control
  del mail, no de la password de esa cuenta (quien la registró eligió esa password). Alguien que verifica una
  cuenta registrada por otra persona con su mail queda logueado con una password que no conoce y que esa otra
  persona sí conoce. Se acepta a cambio de no pedir un login aparte después de ya haber probado el mail.
- Reenviar el mail de verificación a una cuenta ya verificada (por ejemplo, volviendo atrás a una página
  vieja) cierra la sesión: lo que la SPA tenía cargado no es el estado real, y forzar un login nuevo hace que
  lea la cuenta como corresponde.
- Se acepta que la app revele si un email tiene cuenta: en Parla eso no es un dato sensible, y ocultarlo
  en el registro obligaría a resolver por mail un flujo que hoy responde en la pantalla. El registro
  rechaza un email ya usado con un mensaje genérico y traducido ("Intenta con otro email"), sin nombrar
  la cuenta existente. Donde ocultarlo no cuesta nada, no se revela: el reset de password responde lo
  mismo exista o no la cuenta, y el login da el mismo error para email inexistente y password incorrecto.

## Services

El service es la API de la aplicación: cada método público es un caso de uso completo, y es lo que
invoca cualquier punto de entrada (un recurso REST, una tarea `@Scheduled`) para obtener el mismo
comportamiento. Ahí viven las reglas de negocio, el límite transaccional, los efectos (mails) y el
logging de las acciones.

- **Una operación de negocio = un método = una transacción.** Si una acción crea una entidad y sus
  partes, o cambia un estado y registra algo más, todo ocurre en un método `@Transactional`: se aplica
  entera o no se aplica nada.
- `@Transactional` en toda escritura y `@Transactional(readOnly = true)` en toda lectura (declara la
  intención y le permite al driver y a la base optimizar). Se habilita con `@EnableTransactionManagement`
  y un `JpaTransactionManager` en `WebConfig`, el único lugar donde se configura. También enlaza la
  conexión JDBC de la transacción, así que un DAO en `JdbcTemplate` participa de la misma.
- Las reglas se rompen con **excepciones de dominio propias** que llevan los datos del caso como campos
  (`ReservationNotFoundException(id)`), no con `IllegalArgumentException`/`IllegalStateException`: la
  web necesita distinguirlas para responder 404, 409 o un mensaje traducido, y una excepción genérica es
  indistinguible de un bug.
- **Cada service usa sólo su DAO**; para otras entidades depende de otros services, nunca de DAOs
  ajenos. El service dueño de una entidad es donde viven sus reglas (por ejemplo, qué es un tutor
  "publicado"), e ir directo a su DAO se las saltea. Por lo mismo, un DAO no es usado por dos services.
- **Los ids sólo en la entrada del service.** Un id es un `long` que no dice qué representa: dos ids del
  mismo tipo se pasan en el orden equivocado y el código compila igual. Por eso los ids entran sólo por el
  método público que invoca la web (vienen del request): ese método busca las entidades una sola vez al
  principio, dentro de su transacción, y de ahí en adelante los métodos internos y los DAOs reciben
  entidades (`saveReview(User student, Tutor tutor)`), no ids. Con JPA, además, Hibernate asocia una
  entidad con otra a partir de la referencia, sin consultas extra.
- **AOP vía proxy.** `@Transactional`, `@Async` y compañía funcionan porque Spring envuelve el bean en un
  proxy, y eso tiene dos límites silenciosos (no dan error: simplemente no aplican). (1) El proxy sólo
  intercepta los métodos públicos de la interfaz: una anotación en otro método se ignora. (2) Sólo
  intercepta llamadas que vienen de afuera del bean: una llamada vía `this` (self-invocation) no pasa por
  el proxy. Llamarse a sí mismo está bien cuando el método externo ya aporta la transacción que hace
  falta; si el método interno necesita su propio aspecto (otra transacción, ejecución async), se invoca
  desde otro bean.
- **Lo que resuelve SQL lo resuelve SQL**: filtrar (`WHERE`), ordenar (`ORDER BY`), paginar
  (`LIMIT/OFFSET`), contar (`COUNT`), limitar. Traer todo y procesarlo en Java (`findAll()` +
  `stream().filter`, `subList`, `Integer.MAX_VALUE` como límite) hace que memoria y latencia crezcan con
  la tabla en vez de con la página, y desaprovecha los índices.
- **N+1**: un llamado al DAO dentro de un loop convierte una página de 20 elementos en 21 queries, y
  escala con los datos. Se usa `WHERE id IN (...)`, JOINs o sentencias bulk; una acción que afecta muchas
  filas (expirar las solicitudes vencidas, dar de baja el contenido de un usuario) es **un**
  `UPDATE`/`DELETE`.
- **Concurrencia**: el estado compartido es la base, no la JVM. `synchronized` o un mutex no coordinan
  con otras instancias ni con otras transacciones; la consistencia se garantiza con constraints, locks de
  fila (`SELECT ... FOR UPDATE`) y upserts atómicos (`INSERT ... ON CONFLICT`). "UPDATE y, si no
  actualizó, INSERT" es una race condition (TOCTOU).
- Lo que cruza a un thread asíncrono son datos ya resueltos (ids, valores inmutables), no objetos que
  dependan de la transacción que los cargó: el código async corre fuera de esa transacción, y si necesita
  algo de la base, lo relee.

## Persistencia

Un DAO encapsula el acceso a la tabla de una entidad (y a sus tablas dependientes): conoce su SQL y cómo
mapear filas a objetos del dominio.

- **Cada tabla tiene un único DAO dueño**, que concentra sus escrituras; una tabla puente tiene un único
  dueño para lecturas y escrituras. Si una tabla se escribe desde varios lugares, sus invariantes y cada
  cambio de schema hay que rastrearlos en todos.
- **Una tabla que sólo existe como parte de otra entidad no tiene DAO propio**: la maneja el DAO de esa
  entidad (las categorías de un tutor las maneja `TutorDao`; los idiomas que estudia un usuario,
  `UserDao`). Con un DAO aparte, el service dueño de la entidad necesitaría dos DAOs para una sola
  operación, y las reglas de esa parte quedarían repartidas.
- **Un DAO no invoca a otro DAO** y nunca crea ni modifica filas de una tabla ajena. Su query toca una
  tabla ajena sólo para un JOIN que completa la entidad que construye (si `Tutor` tiene un `User`,
  `TutorDao` hace JOIN con `users` para armar el `Tutor`). Cualquier otra necesidad de datos ajenos (un
  filtro, un chequeo de existencia) se resuelve en el service, que es quien conoce el caso de uso.
- El mapeo manual de fila a entidad de una native query (lo que hacen `toReservation`/`toReview` y
  análogos) vive en un único método por entidad, compartido entre quienes la necesitan: una columna nueva
  se mapea en un solo lugar. Nunca se emite esa query dentro de un loop, que es el mismo N+1 con otro
  mecanismo: las relaciones se traen con JOIN en la query y se mapean juntas.
- Un campo de la tabla = un dato: varios valores empaquetados en un string no se pueden filtrar, indexar
  ni restringir con constraints.
- Parámetros siempre bindeados, incluidas las listas (`NamedParameterJdbcTemplate` expande
  `IN (:ids)`): concatenar input al SQL es inyección.
- En un `LIKE`, el input del usuario se escapa (`%`, `_`): si no, un `%` tipeado funciona como comodín.
- Columnas nullable se leen con `getObject`/`wasNull`, no con `rs.getLong()`, que convierte `NULL` en `0`
  y hace pasar "sin valor" por un id válido.
- Un service atrapa la misma excepción de Spring (`DuplicateKeyException`, por ejemplo) sea cual sea la
  implementación del DAO: el `PersistenceExceptionTranslationPostProcessor` traduce lo que tira un DAO JPA,
  y el dialecto de Hibernate usa el mismo traductor que `JdbcTemplate`. Sin eso, una violación de unique
  llega como `DataIntegrityViolationException` (o como la excepción cruda de Hibernate) y el service no la
  reconoce.
- **Schema y migraciones.** `schema.sql` crea todas las tablas sobre una base vacía, con sus FKs y
  constraints (la última defensa de los invariantes, y lo que hace seguras las escrituras concurrentes);
  es idempotente y corre en cada arranque. Sólo crea estructura (`CREATE ... IF NOT EXISTS`): describe
  la base vacía, nunca la cambia. Los datos de catálogo sin los cuales la app no funciona (roles,
  barrios) van en `data.sql`, que el mismo inicializador corre después, con inserts idempotentes: así
  la estructura y los datos no se mezclan en un archivo, y una base vacía igual arranca lista. Todo cambio sobre una base existente (transformar datos, pero
  también agregar, cambiar o borrar columnas y constraints) es una migración en un script aparte, que se
  corre una vez, a mano: la lógica de arranque se ejecuta en cada deploy, y una migración tiene que ser
  deliberada y revisable. Que un `ALTER` sea idempotente no lo vuelve lógica de arranque: igual corre en
  cada deploy, toma locks sobre la tabla y puede reescribirla. **Ninguna migración pierde datos**: son de
  los usuarios, y perderlos es irreversible.
- No poner configuracion de logging en los tests persistence, deberia ser agnostico 
  a eso.

## Listados, búsqueda y paginación

- Un listado paginado necesita el total (`COUNT`, para saber cuántas páginas hay) y la página. Las dos
  queries se arman con el **mismo** constructor de `WHERE` (como `TutorSearchQuery`), para que no puedan
  filtrar distinto.
- **Todo resultado cuya cantidad puede ser arbitraria se pagina.** Si el resultado crece con los datos
  (tutores, reservas, reseñas), traerlo entero hace que la memoria, la latencia y el tamaño de la
  respuesta crezcan con la tabla en vez de con lo que el usuario ve. Sólo se devuelve una lista sin
  paginar cuando su tamaño está acotado por diseño (el catálogo de barrios, las categorías de un tutor).
- **Lo que se pagina devuelve un `PageDTO`**, hecho específicamente para eso: la página y el total
  viajan juntos desde el DAO hasta el recurso, que los pasa a headers. No se devuelven `List` sueltas con el total
  por otro lado, ni tuplas o contenedores ad hoc, porque quien consume el resultado necesitaría
  conocer cómo se armaron para calcular las páginas.
- **Todo listado paginado usa la técnica 1 + 1, tenga o no JOINs.** Un `LIMIT/OFFSET` sobre una query
  con JOINs a relaciones 1-N (un tutor con sus idiomas, categorías y disponibilidad) corta filas y no
  entidades: páginas con menos elementos, o con entidades incompletas, y la única salida sería paginar en
  memoria. La técnica evita eso por construcción:
  1. Una query sin esos JOINs trae sólo los `id` que cumplen los filtros, con `ORDER BY` +
     `LIMIT/OFFSET`.
  2. Una segunda query `WHERE id IN (:ids)` (lista bindeada) trae las entidades completas con sus JOINs
     y el extractor compartido, y el resultado se reordena según los ids del paso 1 (con un `Map` por
     id, no con un segundo `ORDER BY`). Eso no es ordenar en memoria: es preservar, sobre una página ya
     acotada, el orden que el paso 1 resolvió en SQL.

  Se aplica aunque hoy la entidad no tenga JOINs: es un único patrón para todos los listados, así que
  agregar un JOIN 1-N más adelante no rompe la paginación en silencio, y quien revisa no tiene que
  analizar caso por caso si "este sí se puede paginar directo". No existe una variante "sin 1 + 1".
- El `ORDER BY` termina con una columna única (el id) como desempate: con empates, `LIMIT/OFFSET` no es
  determinista, y un elemento puede aparecer en dos páginas o en ninguna.
- Los filtros opcionales se arman como SQL dinámico dentro del DAO, a partir de un objeto de criterios
  tipado (`TutorSearchCriteriaDTO`); la web no sabe nada de SQL.
- El campo de orden sale de un enum (`TutorSortField`), nunca de un string del request: un nombre de
  columna no se puede bindear como parámetro, así que interpolarlo es inyección.
- Un número de página o un tamaño inválidos responden 400, y el tamaño tiene un máximo: son input del
  usuario, y sin límite un solo request podría pedir la tabla entera. Una página después de la última es una
  lista vacía, no un error: el listado se pudo achicar desde que se armó el link.

## Imágenes y archivos

- Los bytes viven en su propia tabla, con su propio DAO; las entidades guardan sólo el id. Así ningún
  listado carga binarios.
- Se sirven por un endpoint dedicado, con el `Content-Type` correcto y **404** si no existen. El fallback
  (un avatar genérico) lo decide la SPA: un 200 con un placeholder esconde que el dato falta. Las
  representaciones llevan el link, nunca los bytes en base64, que no se pueden cachear aparte.
- Tipo y tamaño se validan en el form con un custom validator, para que el error se muestre como
  cualquier otro error de validación. El formato real se detecta por los bytes (el `Content-Type` que
  manda el cliente no es confiable), y eso es trabajo técnico de la web: lo hace una única
  implementación en `webapp` (`FileFormat`), que usan los validators y los getters del form; cada
  validator declara qué formatos acepta (la foto de perfil, sólo imágenes; un certificado, también
  PDF). Así el archivo se rechaza apenas llega el request, y el service recibe el archivo con su
  content type ya resuelto (`FileContentDTO`) y lo guarda tal cual. Todo flujo que suba archivos pasa
  por uno de esos validators.
- El tamaño del request también se limita antes de leer el multipart: si no, un request enorme se lee
  entero a memoria antes de que corra cualquier validación. Excederlo se informa como un error del cliente,
  no como un 500. Ese límite queda con margen por encima del de los validators: si fueran iguales, un archivo
  apenas más grande de lo permitido se cortaría antes de que exista el form, y volvería como un error
  genérico en vez de como error de su campo.

## Modelo de dominio

- `equals`/`hashCode` sólo por id: la identidad de una entidad es su id, no el estado que tenga cargado.
- Primitivas para columnas `NOT NULL` y tipos boxed sólo para las nullable, así el tipo dice si el dato
  puede faltar. Los campos inmutables son `final`, salvo los mapeados de una entidad JPA, que Hibernate
  setea por reflection.
- Los métodos que modifican una entidad JPA son para su DAO: sobre una instancia managed, Hibernate
  escribe cualquier cambio al hacer flush (dirty checking), así que modificarla en otro lado dentro de una
  transacción también termina en la base.
- `toString` nunca incluye passwords, hashes ni datos sensibles: termina en los logs.
- **Instantes: siempre `OffsetDateTime`, nunca `LocalDateTime`.** Tutores y estudiantes viven en zonas
  horarias distintas, y un `LocalDateTime` no es un instante: se interpreta con la zona de la JVM, así que
  la misma fila significaría momentos distintos según el servidor. Todo instante (creación, reserva,
  vencimiento de un token) es `OffsetDateTime`, se guarda en `timestamptz` y se bindea como instante
  (`getObject(col, OffsetDateTime.class)`, `Timestamp.from(x.toInstant())`), nunca pasando por la zona de
  la JVM (`Timestamp.valueOf`, `toLocalDateTime`). `LocalDate`/`LocalTime` sólo para datos que no son un
  instante (una franja semanal recurrente, una fecha), nunca combinados a mano para representar uno.
  Llevarlo a la zona y al formato del usuario es trabajo de la SPA.
- Entre los services y la web viajan entidades: no se crean DTOs en `model` que copian una entidad campo por
  campo (código duplicado que hay que mantener sincronizado). La copia que sí se justifica es la
  representación de la API, porque ahí separa el contrato público del dominio (ver Recursos REST). Un objeto
  compuesto es legítimo cuando representa un concepto del dominio (el calendario de reservas de un tutor, un
  resultado de recomendación); no lo es si sólo empaqueta respuestas independientes para devolverlas en una
  llamada.

## Frontend (SPA)

La SPA presenta y coordina: pide recursos, los muestra y manda las acciones del usuario. Las reglas viven en
la API. Validar en el cliente sirve para avisar antes, nunca como única barrera, porque la API se puede
invocar directo.

- **Un único cliente HTTP** pone la credencial y el idioma, renueva los tokens ante un `401`, interpreta los errores
  y lee los links de paginación. Repartido por los componentes, cada pantalla resolvería distinto una sesión
  vencida.
- **No hay URLs de la API escritas en el código**, salvo la raíz: todas salen de los links que la API devuelve.
- **La URL es el estado de la pantalla**: filtros, página, orden y tab activa van en la ruta o en el query
  string, así se puede compartir, recargar y navegar con atrás/adelante.
- **Toda ruta funciona al entrar directo o recargar.** Las rutas de la SPA (`/tutors/5`) sólo las conoce su
  router, así que el WAR atiende tres destinos: Jersey (un filtro, mapeado último) para `/api/*`, el servlet
  default del container para los archivos del build (`/assets/*`) y un servlet `index` (`jsp-file` de
  `index.html`), declarado al final, que responde `index.html` a todo lo demás. El router decide qué mostrar,
  incluida la página de "no existe". Un path inexistente de la API sigue siendo un `404` en JSON: con
  `index.html` el cliente recibiría un `200` que no es lo que pidió. Por lo mismo, un error de la API nunca
  responde HTML: ninguna página de error del container pisa una respuesta de Jersey.
- Como `index.html` pasa por el compilador de JSP, no contiene `${` ni `<%` propios: se interpretarían como
  JSP.
- **El context path es el mismo en todos lados**: `/paw-2026b-02`, también en el Jetty local. Vite lo fija al
  compilar (`base` en `vite.config.ts`: las URLs de los assets en `index.html` salen absolutas, con ese prefijo),
  así que un WAR sólo funciona bajo el path con el que se compiló. Un `base` relativo no sirve: en `/tutors/5`
  resolvería los assets contra `/tutors/`. El router (`basename`) y la raíz de la API parten de ese mismo valor
  (`import.meta.env.BASE_URL`), nunca de un path escrito a mano.
- En desarrollo, el servidor de Vite hace de proxy de la API hacia Jetty (`server.proxy`): la SPA y la API
  comparten origen igual que en el WAR, sin CORS.
- **Todo valor dinámico se escapa**, que es lo que hace React por defecto: no se usa
  `dangerouslySetInnerHTML`. Cualquier texto que cargó un usuario (un nombre, una presentación, una reseña) puede
  traer HTML o JavaScript, y sin escape es XSS.
- **Cada ruta se carga cuando se visita** (lazy loading): quien busca un tutor no descarga el panel de
  administración. Cada página se importa con `import()` dinámico (`React.lazy`), y Vite genera un archivo aparte
  por cada uno; lo mismo para lo pesado que no se ve al entrar (un modal, un editor). Las imágenes fuera de
  pantalla se difieren con `loading="lazy"`.
- Cada pedido tiene tres finales y la pantalla contempla los tres: cargando, error y vacío. Mientras una acción
  está en curso no se puede volver a enviar.
- Lo que se repite es un componente; todas las páginas comparten header y footer y marcan la sección activa.
- El estado que es del servidor no se copia a un store propio que haya que sincronizar a mano: después de
  modificar un recurso se vuelve a pedir o se usa la respuesta.

## Internacionalización

- La app entera está en dos idiomas (español e inglés): pantallas, mails, mensajes de error,
  `aria-label`s y valores de enums visibles. Todo texto sale de un catálogo y existe en los dos. Nunca quedan
  placeholders sin interpolar (`{0}`).
- **Cada texto vive con quien lo emite**: los de pantalla, incluidos los valores de enums, en los catálogos de
  la SPA; los de error y validación de la API, en los bundles de `webapp`; los templates de mail y sus bundles,
  en `services`. La API no devuelve textos de pantalla.
- Con sesión, el idioma y la zona horaria son los del perfil: el idioma elegido ahí es el de la página y el
  de los mails, así que el usuario ve un solo idioma sin importar lo que pida su browser. Sin sesión, el
  idioma se negocia con el browser, y una cuenta nueva arranca con ese idioma.
- La SPA manda el idioma que está mostrando en `Accept-Language`, y la API lo resuelve en un único lugar. Así
  un error llega en el mismo idioma que la pantalla.
- La SPA muestra los instantes en la zona del usuario. Cuando la respuesta depende de la zona (la grilla
  semanal de un tutor, un mes del calendario), la API usa la del perfil o, sin sesión, la que manda el
  cliente, nunca la de la JVM: la grilla se vería en el reloj del servidor. La grilla que se muestra y la
  reserva que se envía se leen con la misma zona.
- Los mails no tienen un request del cual tomar el idioma: usan el locale y la zona horaria guardados en
  el perfil del destinatario (ver Mails).
- Números, montos, fechas y horas se formatean según el locale, con el mismo criterio en toda la app.

## Mails

- Notificar es parte de la operación de negocio: el mail se dispara desde el método del service que
  ejecuta la acción, así ningún flujo puede olvidarse de avisar. Uno por destinatario y acción, no uno por
  sub-elemento.
- Un mail sólo puede salir si la operación efectivamente ocurrió, y no puede demorar el request (SMTP es
  lento y puede fallar). Las dos cosas se resuelven sin eventos: el service llama a `AfterCommitMailSender.sendAfterCommit(...)`, que registra un
  `TransactionSynchronizationManager.registerSynchronization(...)` y recién en su callback `afterCommit()`
  le pasa el mail a `AsyncMailSender` (`@Async`), un bean distinto; si la transacción hace rollback, ese
  callback nunca corre y el mail no sale. Son dos beans separados a propósito: si
  `AfterCommitMailSender` llamara a su propio método `@Async` por `this`, sería self-invocation (ver
  límites de AOP más abajo) y el mail saldría sincrónico. Todo mail nuevo pasa por ese mecanismo.
- Se escribe en el **locale y la zona horaria guardados del destinatario**, nunca con
  `LocaleContextHolder`: en el thread async no hay request, y aun dentro del request ese locale es el de
  quien hizo la acción, no el de quien recibe el mail.
- Los links apuntan a la ruta de la SPA de la acción concreta (no al home) y se arman con la property
  `app.base-url`, nunca desde `HttpServletRequest`: el header `Host` lo controla el cliente (Host header
  injection). No llevan tokens que den sesión, salvo el login automático que resulta de resetear el password
  o de verificar la cuenta (ver Spring Security).
- El executor de `@Async` tiene que ser un `ThreadPoolTaskExecutor` acotado, con
  `setWaitForTasksToCompleteOnShutdown(true)` (un redeploy no descarta los mails en cola) y un
  `RejectedExecutionHandler` explícito (qué pasa cuando la cola se llena). Sin uno configurado, Spring usa
  un executor que crea un thread por tarea, sin límite. No hace falta un pool dedicado a mails: la app
  tiene un único executor async.

## Logging

- Las acciones de negocio se loguean en los services: ahí se conoce el resultado (ids, estados), y
  quedan registradas sin importar desde dónde se dispararon.
- La configuración productiva es sobria: sin DEBUG global, sin volcar todo a STDOUT, sin `mail.debug`
  (vuelca al log cada conversación SMTP, destinatarios incluidos), sin decenas de archivos rotados, sin
  loggers repetidos para subpaquetes que ya cubre el padre ni loggers de librerías que no se usan. El
  ruido esconde los errores reales.
- `logback.xml` productivo en `src/main/resources`; `logback-test.xml` en `src/test/resources`. El
  `logback-test.xml` de desarrollo de `webapp/src/main/resources` (para loguear distinto al correr local)
  se excluye del WAR con `packagingExcludes` del `maven-war-plugin` en el POM padre: Logback prefiere
  `logback-test.xml` si lo encuentra en el classpath, así que si llegara al WAR, producción loguearía con
  la configuración de desarrollo. Es el único mecanismo para separar desarrollo de producción; no se
  duplica con profiles de Maven.
- Cada logger se declara `private static final Logger LOGGER = LoggerFactory.getLogger(X.class);` con
  `org.slf4j`, nunca con la clase concreta de Logback: el código depende de la fachada, no del binding.
- No se loguean passwords, hashes ni tokens.

## Configuración y secretos

- Credenciales de base y de mail y la key que firma los JWT se leen de properties externas o variables de
  entorno; **nunca** están en el repo, ni siquiera como valor por defecto. Lo que entra a git queda en la
  historia para siempre, y un default hace que un entorno mal configurado arranque igual, con un secreto
  conocido.
- La configuración de test está separada de la productiva y no la pisa.
- Nada secreto llega a la SPA: su código lo lee cualquiera que abra la página.
- El `README.md` documenta cómo levantar el entorno y con qué usuario probar cada nivel de acceso.

## Tests

**Qué se testea.** `persistence` (las queries), `services` (la lógica de negocio) y `frontend` (la lógica de
las pantallas): ahí está casi todo lo que puede fallar. La API es delgada por diseño y no lleva tests
automatizados: lo que vale la pena testear de un request ya vive en el service que invoca, y el resto
(status, headers, links, acceso) se verifica con requests reales contra la app levantada. Se testea código
propio, no el framework ni las librerías (que Jersey convierta un parámetro, que el schema se cree: si el
schema estuviera mal, los tests de DAO ya fallarían). No se escriben
tests de concurrencia con threads compitiendo: son no deterministas (que pasen no prueba que no
haya una race condition, y uno que falla de a ratos le quita confianza a toda la suite); la correctitud
concurrente se garantiza por diseño, con constraints, locks y upserts.

**Un test, un motivo de falla.** En el backend, cada test tiene tres bloques separados por una línea en blanco y
comentados (`// Arrange`, `// Act`, `// Assert`), y el Act es **una sola** llamada: la del método bajo
prueba. Si la preparación o la verificación usaran otros métodos del código productivo, un bug en ellos
haría fallar tests que no los prueban, con un mensaje que apunta al lugar equivocado.

- **Services**: tests unitarios. El único objeto real es el service bajo prueba; su DAO y cualquier otro
  service son mocks de Mockito, y el escenario se describe stubbeándolos: "existe un usuario" es
  `when(userDao.findById(...)).thenReturn(...)`, no una llamada a `userService.create(...)`. En todo el
  test hay una sola llamada a un service, la del método bajo prueba.
- **Persistencia**: una sola llamada a un DAO por test, la del método bajo prueba. Lo que hace falta de
  antemano (usuarios, tutores, reservas) se inserta con SQL directo vía `JdbcTemplate`, y el resultado se
  verifica consultando las tablas con SQL (`JdbcTestUtils.countRowsInTableWhere`, `queryForObject`): si el
  test de `create` verificara con `findById`, un bug en el mapeo de `findById` haría fallar el test de
  `create`.
- **Frontend**: se renderiza el componente y se usa como lo haría una persona (encontrar un botón por su
  texto o rol, hacer click, escribir), y se verifica lo que la pantalla muestra. La API se simula en el borde
  HTTP, no reemplazando funciones propias: así el test también cubre el cliente HTTP y no se rompe al mover
  código. Sin snapshots de pantallas enteras, que cambian con cualquier retoque y se aprueban sin leer. Va
  primero lo que tiene lógica: validaciones, fechas y zonas horarias, estado en la URL, renovación de
  los tokens y los estados de carga, error y vacío. Un test puede tener varias interacciones, si son los pasos de un mismo
  comportamiento. Lo de no verificar la implementación vale igual: se comprueba lo que aparece en pantalla,
  no qué función se llamó.

**Se testea comportamiento, no implementación.** Un test verifica lo que el método le promete a quien lo
llama: el valor que devuelve, la excepción que lanza, el estado que deja. **`Mockito.verify()` está
prohibido, sin excepciones**, porque verifica otra cosa: cómo está escrito el método (a qué colaborador
llamó, cuántas veces, con qué argumentos). Eso tiene tres problemas:

1. Se rompe con refactors que no cambian el comportamiento: reemplazar un loop de llamadas al DAO por una
   sentencia bulk (lo que pide la regla de N+1) rompe un test que verificaba esas llamadas, aunque el
   resultado sea idéntico.
2. Puede pasar con el comportamiento roto: verificar que se llamó a `reservationDao.confirm(id)` no dice
   si la reserva quedó confirmada; eso lo prueba el test del DAO.
3. Es tautológico: copia la implementación dentro del test, así que sólo confirma que el código está
   escrito como está escrito.

Tampoco se usa para efectos hacia afuera, como un mail: lo que el test verificaría es el mecanismo con
que el service lo dispara (en esta app, llamar a `AfterCommitMailSender.sendAfterCommit`), otro detalle de
implementación que puede cambiar sin que cambie nada de lo que recibe el destinatario. Lo que decide si
una operación procede se testea por su resultado o por la excepción que lanza. Por la misma razón está
prohibida cualquier otra forma de capturar interacciones (`ArgumentCaptor`, `doAnswer` +
`AtomicReference`/`AtomicBoolean`) o de inspeccionar la implementación con reflection.

**En el backend, los dobles son mocks de Mockito y la clase bajo prueba es la productiva.** Nada de subclases, clases
anónimas, stubs escritos a mano ni fakes in-memory, ni de la clase bajo prueba ni de sus colaboradores:
reimplementar la clase bajo prueba hace que el test pruebe otra clase, y un doble escrito a mano es código
extra que puede tener sus propios bugs y alejarse del contrato real. Un test armado así está mal desde la
base, así que se reescribe en lugar de parchearse. Por lo mismo, un DAO no se parte en una variante para
tests y otra para producción.

- `@ExtendWith(MockitoExtension.class)` es lo que hace que se interpreten `@Mock` (un mock nuevo para
  cada test) e `@InjectMocks` (crea la clase bajo prueba inyectándole esos mocks, como Spring inyectaría
  sus dependencias).
- Los tests de DAO corren contra una base en memoria (HSQLDB), con tests `@Transactional` que hacen
  rollback al terminar: cada corrida arranca de cero y cada test se revierte solo. Ni la base real (estado
  compartido, no reproducible) ni mocks de `Connection`/`Statement`/`ResultSet` (gran parte del trabajo lo
  hace `JdbcTemplate`, y el test terminaría probando la configuración del mock). Una query que usa
  features propias de Postgres necesita un test que realmente la ejecute: si nunca corre en un test,
  puede estar rota sin que nadie lo note hasta producción.
- Casos múltiples (valores de un enum, variantes de una entrada) → `@ParameterizedTest`: cada caso se
  reporta por separado, y un assert que falla no esconde a los siguientes.
- Todo test valida lo que su nombre promete, con asserts reales: nunca sólo `assertDoesNotThrow`, que
  pasa con cualquier comportamiento que no explote. Todo bug corregido recibe un test de regresión.
- La cobertura va donde está el riesgo: los services con más lógica de dominio, los métodos que modifican
  muchas filas y toda query con filtros dinámicos. Un test que sólo comprueba que el service le pasa el
  llamado al DAO prueba a Mockito, no al código.

## Código que no se escribe

Cada línea es código para mantener y un lugar más donde puede haber un bug. Antes de agregar algo,
preguntarse si resuelve un problema real y si el framework ya lo resuelve.

- No se reimplementa lo que Spring, Jersey o el framework del frontend ya proveen: conversión de parámetros,
  validación, negociación de contenido, routing.
- Una dependencia nueva del frontend se justifica por lo que ahorra: cada una agranda lo que descarga el
  usuario.
- Una clase de más de ~300 líneas o un método de más de ~30 se parten: cuestan leerse y casi siempre
  hacen más de una cosa. Helpers estáticos o DTOs sueltos dentro de un service suelen indicar una
  abstracción que falta, o código que sobra.
- No hay dos clases casi iguales para casos análogos (dos DAOs de tokens idénticos son uno
  parametrizado).
- Nombres agnósticos del canal y de la implementación (`VerificationTokenService`, no
  `EmailVerificationTokenService`): si el canal cambia, el nombre no miente.
- Constantes (tamaños de página, límites) definidas una sola vez: dos definiciones del mismo valor
  terminan divergiendo. Sin magic numbers, ni strings mágicos como contrato entre capas.
- Sin código muerto (la historia queda en git) ni features a medias expuestas en la UI (estados
  inalcanzables, botones que no hacen nada).
- Nada de protocolos inventados: si HTTP ya tiene un verbo, un status o un header para algo, se usa ése, no un
  `{"success": false}` dentro de un `200`.

## UX

- Los mensajes describen lo que realmente pasó (si hay login automático tras resetear el password, el
  mensaje no dice "iniciá sesión").
- Todo estado vacío tiene un call to action: si el usuario no tiene nada, la pantalla le dice qué hacer.
- Las acciones destructivas o terminales (eliminar, cancelar, dar de baja) piden confirmación.
- Si un submit falla, se conserva el contexto: tab seleccionada, valores cargados, filtros activos.
- No se piden datos que ya se conocen del usuario logueado.
- Números, montos, fechas y horas con formatos consistentes y localizados.
- Paginación completa (anterior/siguiente, tamaño de página) y tolerante a valores inválidos.
- Los flujos con archivos permiten subirlos desde la propia página.
- Antes de cada release se recorre la app entera en los dos idiomas y con inputs inválidos.

## Build y repositorio

- Todas las versiones (dependencias y plugins) se declaran una sola vez, en
  `dependencyManagement`/`pluginManagement` del POM padre; los hijos no redeclaran versiones ni `groupId`
  propio, ni pisan la versión de Java. Con una sola fuente, actualizar es un cambio en un lugar, y no
  pueden convivir dos versiones de una librería en módulos distintos (compila, pero falla en runtime).
- Scopes declarados en el padre: `javax.servlet-api` → `provided` (lo aporta el container; incluirlo en
  el WAR genera conflictos de classloader); JUnit, Mockito y HSQLDB → `test` (no viajan en el WAR).
- `mvn package` es suficiente para todo: `frontend-maven-plugin` instala la versión de Node fijada en el POM,
  instala las dependencias con `npm ci` (respeta el lockfile; `npm install` lo puede reescribir), compila el
  frontend minificado y corre sus tests, y uno que falla rompe el build. Nadie depende del Node de su
  máquina, y el lockfile versionado hace que todos resuelvan las mismas dependencias.
- Un solo framework de test en el backend, JUnit 5: un test de JUnit 4 mezclado no falla, simplemente no
  corre (la plataforma de JUnit 5 lo ignora sin el motor vintage).
- Cada módulo declara sólo lo que usa; sin properties duplicadas con nombres parecidos.
- El repo contiene fuente, no resultados ni archivos personales: nada de `target/`, `.war`, `node_modules/`,
  el build del frontend, archivos de IDE (`.idea`, `.vscode`), datasets, PDFs ni planes de agente. Lo
  generado se reconstruye y sólo agrega ruido y conflictos. El `.gitignore` cubre todo eso, incluidas las
  properties con secretos.

## Proceso de equipo

- Una historia está terminada cuando sigue este documento, tiene tests, está traducida, fue revisada y se
  probó deployada.-

## Decisiones no obvias

- `UserService.isPasswordEmpty` reconoce a los usuarios migrados de una versión anterior que quedaron con
  password vacío (su hash corresponde al string vacío; no es un chequeo de `null`), para dejarlos entrar y
  pedirles que lo cambien: la web se lo informa a la pantalla para que el listado de tutores muestre el modal
  de "cambiá tu password". No es un chequeo general de "¿tiene password?" ni reemplaza la validación de
  credenciales.
