# AGENTS.md — TPE Primera entrega (Spring MVC + JSP + JDBC)

> **Uso de este archivo**: es la guía de desarrollo de la **primera entrega** y debe existir como
> **único** archivo de contexto del repositorio, con el nombre `AGENTS.md`, versionado y compartido.
> No mantener copias paralelas (`CLAUDE.md`, `GEMINI.md`, etc.) ni agregarlo al `.gitignore`.
> Mantenerlo corto, accionable y atemporal: acá van reglas de arquitectura e implementación. No van
> cronogramas, fechas de sprint, bibliografía, árboles de archivos, schema de la base ni lógica de
> producto (eso vive en el backlog). Si una decisión técnica cambia, se actualiza este archivo en el
> mismo commit.

## Contexto técnico

- Aplicación web en **Java 21**, arquitectura en capas según **DDD**, inyección de dependencias con **Spring**.
- Capa web: **Spring Web MVC** (MVC + Front Controller). Vistas: **JSP + JSTL**, sin código Java.
- Persistencia: **JDBC** (Spring `JdbcTemplate`). Base de datos: **PostgreSQL**.
- Build: **Maven** multi-módulo. `mvn clean package` produce un WAR que, deployado contra una base
  vacía con permisos, crea todas sus tablas y funciona.

## Idioma del código

- **Todo lo que es código está en inglés**: nombres de clases, métodos, variables, parámetros,
  constantes, paquetes, tablas y columnas de la base, nombres de branches, mensajes de commit y
  descripciones de PR. Sin `spanglish` (`getTutorDisponibilidad`, `crearReserva`).
- **Todos los comentarios y los Javadoc están en inglés.** Un archivo no mezcla comentarios en dos
  idiomas.
- **Los paths de URL y los nombres de parámetros de request también en inglés** (`/new-tutor`, no
  `/nuevo-tutor`; `?query=`, no `?consulta=`).
- **Única excepción**: el texto que ve el usuario, que no vive en el código sino en los bundles de
  i18n (`messages.properties`, `email_messages.properties`) y sale traducido en los dos idiomas. Las
  claves de esos bundles son identificadores → en inglés (`tutor.search.title`, no
  `tutor.busqueda.titulo`).
- Aplica **a todo el repo, no sólo al código nuevo** (regla de oro 3): lo que está en español se
  migra a inglés cuando se toca el archivo, por patrón y no por instancia.

## Reglas de oro

1. **Nadie commitea lo que no entiende.** Todo código generado por un agente se lee, se valida y se
   entiende antes de mergear. En la demo la cátedra pregunta por detalles de implementación (cómo
   funciona una búsqueda, dónde vive un permiso, qué hace ese JavaScript) y no saber responder
   penaliza. Si nadie puede explicarlo, no se entrega.
2. **El feedback de la cátedra es el backlog de máxima prioridad.** Cada observación se convierte en
   un issue con criterio de verificación, y se resuelve **por patrón, no por instancia**: si marcan un
   N+1 en un método, se buscan todos los N+1 del repo. Reincidir cuesta más que el error original.
3. **Cada regla de este archivo se aplica en todo el repo**, no sólo en el código nuevo.

## Requisitos obligatorios del enunciado

No cumplirlos es causal de aplazo, no de descuento. Cada uno tiene que estar **demostrable en la
demo** y cubierto por el checklist de entrega:

- **Niveles de acceso por permisos**: al menos dos roles con capacidades distintas, resueltos por
  Spring Security. Modelar roles por conjuntos de operaciones afines, no 1:1 con "tipos de usuario";
  un usuario puede tener más de un rol.
- **Internacionalización**: la aplicación entera en dos idiomas, incluidos mails, mensajes de error,
  `aria-label`s y valores de enums visibles.
- **Logging**: configurado por niveles, sobrio en producción.
- **Mailing**: mails transaccionales del dominio, en el idioma del destinatario.
- **Queries no triviales**: al menos una búsqueda vertical con varios filtros combinables, paginada y
  resuelta en SQL.
- **Manejo de imágenes**: upload, almacenamiento y servido.

## Módulos y dependencias

- `model`: entidades de dominio puras. Sin dependencias de Spring, servlet ni serialización.
- `persistence-contracts` (interfaces de DAO) / `persistence` (implementación JDBC). Único lugar del
  proyecto donde existe SQL.
- `service-contracts` / `services`: lógica de negocio, transacciones, mailing.
- `webapp`: controllers, forms, configuración de seguridad, JSP.

Grafo de dependencias (Maven multi-módulo, 6 módulos):

```
model                       (Java puro, cero dependencias)
 ├─ persistence-contracts   → model
 │   └─ persistence         → persistence-contracts, spring-jdbc, postgresql (runtime)
 ├─ service-contracts       → model
 │   └─ services            → service-contracts, persistence-contracts, persistence (runtime)
 └─ webapp (war)            → service-contracts, model, services (runtime)
```

Reglas de dependencia:

- `webapp` depende de `service-contracts`; de `services` sólo con scope `runtime`. Nunca de
  `persistence`, `persistence-contracts` ni `spring-jdbc`.
- `services` compila contra `persistence-contracts`, no contra `persistence`.
- Prohibido tocar la base desde `webapp`: ni SQL en `WebConfig`, ni DAOs desde filtros o configuración
  de seguridad. Si un filtro necesita datos, consume un service.
- El nombre de cada paquete se corresponde con su path real en disco.

## Maven

- Todas las versiones (dependencias y plugins) se declaran **una sola vez** en
  `dependencyManagement`/`pluginManagement` del POM padre. Los hijos no redeclaran `<version>` ni
  `<groupId>` propios, no redeclaran versiones de plugins y no pisan la versión de Java del padre.
- Scopes correctos declarados en el padre: `javax.servlet-api` → `provided`; JUnit, Mockito y la base
  embebida de tests → `test`.
- Un solo framework de test: JUnit 5. No mezclar JUnit 4.
- Cada módulo declara sólo lo que usa; sin properties duplicadas con nombres parecidos.
- El repo no incluye `target/`, `.war`, archivos de IDE (`.idea`, `.vscode`), archivos `.mvn` vacíos,
  datasets de scraping, PDFs, planes de agente ni código muerto. Lo que deja de usarse se borra: la
  historia queda en git.

## Controllers (capa web)

- Delgados: reciben un form ya validado, invocan **una** operación del service (Façade) y arman el
  `ModelAndView`. Prohibido:
  - Lógica de negocio u orquestación de varios services en un mismo request. Si una acción crea una
    entidad y sus recursos asociados, es **una** operación transaccional del service.
  - Chequeos de autenticación, roles u ownership (`hasRole(...)`, "si está logueado redirijo",
    "¿este usuario puede editar este recurso?"). Eso es de Spring Security.
  - Validar, parsear o normalizar inputs a mano (`trim`, comparación de passwords, detección de MIME).
  - Decidir el status HTTP con `if`/`instanceof` sobre lo que devuelve el service.
  - Patrón "primero busco, después actúo": se invoca la acción de negocio, que lanza excepción de
    dominio si el recurso no existe o el estado es inválido.
- Validación: Bean Validation en los forms (`@Valid`) + custom validators para reglas propias.
  Normalización simple en los getters del form.
- Parámetros tipados (enums, números, ids, fechas): que Spring convierta; nunca recibir strings y
  parsear a mano.
- Usuario actual: un único `@ControllerAdvice` con `@ModelAttribute` / `@AuthenticationPrincipal`.
  Nunca casts manuales de `authentication.getPrincipal()` repetidos por controller.
- Errores: los services lanzan excepciones de dominio y un `GlobalExceptionHandler` las mapea a
  status/vistas de forma centralizada. Parámetro inválido (página negativa, id malformado) → **400**;
  recurso inexistente → **404**. Las excepciones llevan los datos del recurso como campos propios;
  nunca se parsean de la request ni del mensaje de error. Nunca se muestra el mensaje crudo de una
  excepción interna al usuario.
- La base URL de la app (para links en mails) es una property (`@Value("${app.base-url}")`); nunca se
  construye desde `HttpServletRequest` (Host header injection).
- La navegación se resuelve con paths y redirects HTTP; el service nunca decide a dónde redirige.

## Spring Security

- **Todas** las reglas de acceso (rol, autenticado/anónimo, ownership de recursos) viven centralizadas
  en la configuración de seguridad, con SpEL/`WebExpressionAuthorizationManager` o un
  `PermissionEvaluator` para ownership. Ni controllers ni services deciden acceso. Elegir un mecanismo
  (config central) y sostenerlo; no alternar con `@PreAuthorize` sin criterio.
- Cada endpoint tiene su regla explícita. Nada de `anyRequest().permitAll()` con excepciones sueltas:
  el default es denegar. Un GET y su POST correspondiente tienen la misma protección.
- No re-chequear en el service lo que la configuración ya garantiza (es una query redundante).
- **`PasswordEncoder`: `BCryptPasswordEncoder`, nunca `PlainTextPasswordEncoder`** ni ningún encoder
  que no hashee. Se usa de forma consistente en toda la app, tanto al autenticar como al crear/modificar
  el password de un usuario.
- `rememberMe()` configurado, con key fuerte externalizada. Nunca hardcodeada ni con un default en el
  repo: una key pública permite forjar tokens.
- Las acciones sensibles se autorizan contra el **usuario autenticado**, jamás contra un token
  incluido en un link de mail (cualquiera con el link operaría sobre recursos ajenos).
- Deshabilitar o banear un usuario corta sus sesiones activas de inmediato; no alcanza con impedir
  futuros logins.
- Login automático tras verificar la cuenta, registrarse o resetear password, invalidando la sesión
  anterior. Tras interceptar una acción con login, redirigir a la acción original, no al home.
- No revelar si un email/cuenta existe (ni en registro ni en reset de password).
- Recursos estáticos excluidos con `webSecurityCustomizer`/`web.ignoring()`, no `permitAll()`.
- `invalidSessionUrl` configurado.

## Services

- Acá vive la lógica de negocio, con **excepciones de dominio propias** (no `IllegalArgumentException`
  / `IllegalStateException` para reglas de negocio).
- Cada service usa **su** DAO; para otras entidades depende de otros **services**, nunca de DAOs
  ajenos. Un mismo DAO no puede ser accedido por dos services distintos.
- `@Transactional` en toda escritura; `@Transactional(readOnly = true)` en toda lectura. Toda
  operación que dispara varios writes va bajo una única transacción. 
- **AOP vía proxy, dos limitaciones a respetar siempre**: (1) el proxy sólo conoce los métodos
  **públicos** de la interfaz; un `@Transactional`/`@Async`/etc. en un método que no es parte de la
  interfaz pública se ignora **en silencio**, sin error. (2) al ser un decorator, sólo intercepta
  llamadas hechas **desde afuera** del bean; si la implementación se llama a sí misma vía `this`
  (self-invocation), esa llamada no pasa por el proxy y el aspecto no se dispara. Ambos son errores
  frecuentes y silenciosos: si un método necesita transacción/async, se invoca desde otro bean, nunca
  desde `this`.
- Habilitado con `@EnableTransactionManagement` en `WebConfig` (`webapp`) más un `@Bean
  PlatformTransactionManager` (`DataSourceTransactionManager` sobre el `DataSource`). Es el único lugar
  donde se configura el transaction manager.
- Nada de procesar en memoria lo que resuelve SQL: filtrar → `WHERE`; ordenar → `ORDER BY`; paginar →
  `LIMIT/OFFSET`; contar → `COUNT`; limitar → en la query. Prohibidos `findAll()` + `stream().filter`,
  `subList`, `Integer.MAX_VALUE` como límite y cualquier variante de "traigo todo y filtro después".
- **N+1 prohibido**: nunca llamar al DAO dentro de un loop. Usar `WHERE id IN (...)`, JOINs o
  sentencias bulk. Una acción que afecta a muchas filas (dar de baja todo el contenido de un usuario,
  expirar solicitudes vencidas) es **un** UPDATE/DELETE, no un loop.
- Concurrencia: jamás sincronización manual (`synchronized`, mutex de sesión). Upserts con
  `INSERT ... ON CONFLICT` de Postgres, no UPDATE-luego-INSERT (race condition TOCTOU).
- Los métodos `@Async` reciben datos planos (ids, DTOs), nunca objetos cargados dentro de otra
  transacción.
- `UserService.isPasswordEmpty` chequea un **string vacío**, no un password `null`: existe
  únicamente para reconocer usuarios migrados de una iteración anterior que quedaron con password
  vacío, y permitirles loguearse igual. No es un chequeo general de "¿tiene password seteado?" ni
  reemplaza la validación normal de credenciales. El valor se expone a `TutorController`, que lo usa
  para decidir si `tutores.jsp` muestra el modal de "cambiá tu password" o no.

## Persistencia (JDBC)

- **Exclusividad de tabla por DAO**: cada tabla es escrita por un único DAO, y las tablas puente
  tienen un dueño único que concentra sus lecturas **y** escrituras (nunca "un DAO la escribe y otro
  la lee").
- `RowMapper`s como `private static final`, compartidos y reutilizados entre DAOs cuando mapean la
  misma entidad. Jamás una subquery dentro de un `RowMapper`: se hace JOIN y se agrupa el result set
  en memoria.
- Un campo de la tabla = un dato: no empaquetar varios valores en una misma columna string.
- Parámetros siempre bindeados (nombrados o posicionales); las listas se pasan como parámetro, nunca
  concatenadas al SQL.
- `LIKE`: escapar `%` y `_` del input del usuario.
- Columnas nullable: no leer con `rs.getLong()` (convierte NULL en 0); usar `getObject`/`wasNull`.
- Constantes (page size, límites) definidas una única vez y usadas en todas partes; sin magic numbers.
- `schema.sql` crea todas las tablas al deployar sobre base vacía, con las FKs y constraints
  correspondientes. DDL estructural y migraciones de datos van separados, y las migraciones nunca
  corren como lógica de arranque de la aplicación.
- Entre iteraciones no se pierde información: toda migración preserva los datos existentes
  (perderlos se penaliza con 2 puntos).
- La configuración de la conexión a la base (DataSource, JdbcTemplate) no vive en persistence, 
sino en el WebConfig de webapp: es el único lugar del repo donde se define la conexión
- **Los DAOs no se referencian entre sí**: un DAO nunca invoca a otro DAO. La única razón válida para
  que la query propia de un DAO toque una tabla ajena es un JOIN para completar una entidad del
  dominio que compone a otra — por ejemplo, si `Tutor` tiene un `User`, `TutorDao` puede hacer JOIN
  con `users` para armar el `Tutor` completo. Fuera de ese caso (un filtro, un existence check, o
  cualquier otro dato de una tabla ajena que no sea para construir la propia entidad), el DAO no la
  consulta por su cuenta: esa necesidad se resuelve un nivel arriba, en el service, componiendo el
  resultado de los services/DAOs correspondientes. Y en ningún caso, ni siquiera vía JOIN, un DAO
  **crea o modifica** filas de una tabla ajena: `UserDao` es el único que escribe `users`, `TutorDao`
  es el único que escribe `tutors`, cada uno sobre la suya.

## Búsqueda y paginación

- **Toda pantalla que lista resuelve con 2 queries**, siempre, tenga o no JOIN la entidad listada:
  un `COUNT` con los mismos filtros, y la página con la técnica de **"1 + 1 queries"**, en dos pasos:
  1. Query sin JOIN que trae sólo los `id` que matchean los filtros, con `ORDER BY` + `LIMIT/OFFSET`.
  2. Segunda query `WHERE id IN (:ids)` (lista bindeada con `NamedParameterJdbcTemplate`, nunca
     concatenada) que trae las entidades completas —con los JOINs que hagan falta y el `RowMapper`
     compartido que agrupa el result set (ver "Persistencia (JDBC)")— reordenando el resultado según
     el orden de ids del paso 1. Esto no es "ordenar en memoria" un dataset (prohibido más abajo): es
     preservar, para un subconjunto ya acotado por la página, un orden que la query 1 ya resolvió en
     SQL.
  Es regla de negocio, no una optimización condicionada a si la entidad tiene relaciones: **ningún**
  DAO pagina trayendo la entidad completa en una única query con `LIMIT/OFFSET`, la tenga joineada o
  no. Nunca se pagina, filtra ni ordena en memoria.
- Los filtros opcionales se arman como SQL dinámico dentro del DAO, agregando cláusulas y parámetros
  según los criterios presentes. La capa web sólo pasa un objeto de criterios tipado.
- El campo de ordenamiento se valida contra una whitelist (o un enum): nunca se interpola en el SQL un
  nombre de columna que venga del request.
- Búsqueda y filtros se envían con un único `<form method="get">`, para que la URL sea compartible y
  el browser haga el encoding. La paginación conserva los filtros activos.
- Página fuera de rango o inválida → 400 o primera página, nunca 500.

## Manejo de imágenes y archivos

- Los bytes viven en su propia tabla, con su propio DAO, separada de la entidad de dominio: los
  listados nunca cargan binarios, sólo ids/metadata.
- Se sirven por un endpoint dedicado que devuelve el `Content-Type` correcto y **404** si no existe
  (nunca 200 con un placeholder: el fallback lo decide la vista).
- Tipo y tamaño se validan con un custom validator en el form. La detección de MIME y la conversión a
  la representación de dominio son responsabilidad del service, en una sola implementación compartida
  por todos los flujos que suban archivos.
- El límite de upload se configura en el `MultipartResolver` y el error se maneja como cualquier otra
  validación, no como un 500.

## Models

- `equals`/`hashCode` basados únicamente en el id.
- Primitivas (no boxed) para columnas `NOT NULL`; los campos inmutables se declaran `final`.
- `toString` jamás incluye password/hash ni datos sensibles.
- **Fechas y horas: siempre `OffsetDateTime`, nunca `LocalDateTime`.** Todo instante (creación,
  reserva, cancelación, expiración de token) se modela con `OffsetDateTime`, se persiste en columnas
  `timestamptz` y se bindea en JDBC como instante (`getObject(col, OffsetDateTime.class)`, o
  `Timestamp.from(x.toInstant())` / `ts.toInstant()`), nunca convirtiendo por la zona por defecto de
  la JVM (`Timestamp.valueOf`, `toLocalDateTime`). `LocalDateTime` está prohibido en todas las capas
  (model, DAOs, forms, services, tests): pierde el offset y hace que el mismo instante se interprete
  distinto según la zona del servidor. `LocalDate`/`LocalTime` se usan sólo para datos que no son un
  instante (una hora de disponibilidad semanal recurrente, una fecha de vigencia), nunca combinados a
  mano para representar uno. El formateo al locale del usuario es responsabilidad de la vista.
- Los modelos son suficientes para la vista: no crear DTOs paralelos que dupliquen el dominio y hagan
  perder Expression Language en los JSP.

## Vistas (JSP)

- Sin código Java; JSTL estándar (`http://java.sun.com/jsp/jstl/core`).
- **Todo** valor dinámico escapado con `<c:out>`/`escapeXml`, incluso dentro de atributos (`title`,
  `value`, `style`, `alt`). XSS es error grave.
- Todo texto visible sale de `messages.properties` vía `<spring:message>`: títulos, hints, labels,
  `aria-label`s, mensajes de error y los valores de enums mostrados al usuario. Nada hardcodeado en
  ningún idioma; nunca dejar placeholders sin interpolar (`{0}`).
- URLs con `<c:url>`/`<c:param>`, que hacen el encoding. Nunca armar query strings con `StringBuilder`.
- Renderizado según rol con la taglib de Spring Security, no con objetos calculados en Java.
- No usar `messageSource.getMessage(...)` en controllers/services para labels estáticos de la vista.
- Layout consistente: todas las páginas usan el mismo header/footer y marcan la sección activa.

## i18n y mails

- Locale por negociación HTTP (`Accept-Language`) + override manual persistido en el usuario. Nunca
  solamente por query param.
- Los mails se envían en el **locale guardado del destinatario**; jamás `LocaleContextHolder` en un
  contexto async, que toma el locale de quien disparó la acción.
- Ubicación de recursos: en services/src/main/resources viven los mails — templates Thymeleaf y sus bundles 
  de i18n — todo junto, sin repartir recursos de mailing entre módulos. En webapp/src/main/resources vive el i18n 
  de las vistas JSP (messages.properties de la capa web). Cada módulo tiene sus propios bundles; no se comparte 
  ni se referencia el messages.properties de uno desde el otro.
- Los links de los mails apuntan a la acción concreta (no al home) y no incluyen tokens que otorguen sesión. 
  Enviar el mail es parte de la operación del service: ningún flujo puede "olvidarse" de notificar, y una acción 
  no genera un mail por cada sub-elemento cuando corresponde uno por usuario.
- El executor async (ThreadPoolTaskExecutor) se configura con setWaitForTasksToCompleteOnShutdown(true) y un 
  RejectedExecutionHandler.
- **Todo método que envía mail lleva `@Async`.** Olvidarlo es un error real detectado por la cátedra:
  el envío queda bloqueando el request. No se crea un pool de threads dedicado a mailing: está fuera
  del scope de la materia; se reutiliza el único executor `@Async` ya configurado.
- Números, montos, fechas y horas se formatean según el locale, con el mismo criterio en toda la app.

## Logging

- Las acciones de negocio se loguean en los services, no en los controllers.
- Configuración productiva sobria: sin DEBUG global, sin volcar todo a STDOUT, sin `mail.debug`, sin
  decenas de archivos rotados, sin loggers duplicados (no repetir para un subpaquete lo ya definido en
  el padre) ni loggers de librerías que no usamos.
- `logback.xml` productivo en `src/main/resources`; `logback-test.xml` sólo en `src/test/resources`.
- Si además se usa un `logback-test.xml` de desarrollo en `src/main/resources` (para que Eclipse/Jetty
  loguee distinto que el WAR de producción), el `maven-war-plugin` del POM padre lo excluye del WAR con
  `packagingExcludes` — es el único mecanismo de este proyecto para diferenciar dev de producción; no
  duplicar con profiles de Maven.
- Cada logger se declara `private static final Logger LOGGER = LoggerFactory.getLogger(X.class);`
  usando siempre `org.slf4j.Logger`/`LoggerFactory`, nunca la implementación concreta (Logback
  directamente), para no acoplarse al binding.

## Configuración y secretos

- Credenciales de base, de mail y la key de remember-me se leen de properties externas o variables de
  entorno. **Nunca** en el repo, ni siquiera como valor por defecto.
- La configuración de test está separada de la productiva y no la pisa.
- El `README.md` documenta cómo configurar el entorno y las credenciales de al menos un usuario por
  cada nivel de acceso.

## Tests

- **Alcance: sólo `persistence` y `services` se testean.** `webapp` (controllers, forms, validators,
  filtros, configuración de seguridad, JSP) no tiene tests propios en esta entrega. No se agregan
  `@WebMvcTest`, `MockMvc` ni tests de integración end-to-end sobre la capa web.
- **Formato AAA obligatorio**: todo `@Test` se estructura en tres bloques secuenciales, separados por
  una línea en blanco y comentados como tales — `// Arrange`, `// Act`, `// Assert`. Arrange prepara
  datos y colaboradores; Act ejecuta **una sola** llamada al método bajo prueba; Assert verifica el
  resultado. Nada de lógica de negocio ni llamadas adicionales mezcladas en el bloque Act.
- **Services**: unitarios puros. Un test de service ejercita **un único service, el que está bajo
  prueba, y sólo la operación que se testea**. Todo colaborador (su DAO y cualquier otro service) es
  un mock de Mockito: nunca se instancia ni se invoca un segundo service real para preparar datos o
  verificar resultados. Además, en todo el test hay **una sola llamada a un método de service**: la
  del método bajo prueba. Si se testea `bookingService.cancel(id)`, esa es la única invocación a un
  service del test; ni `bookingService.create(...)` para armar el estado previo, ni
  `bookingService.findById(...)` para verificarlo (para eso están los stubs del DAO y el valor
  devuelto). Es lo que garantiza que el test sea realmente unitario. Si el test necesita "un usuario
  existente", eso es `when(userDao.findById(...)).thenReturn(...)`, no una llamada a
  `userService.create(...)`. Se testea
  el comportamiento expuesto: valor devuelto, estado, excepciones lanzadas. Prohibido
  `Mockito.verify()`, `doAnswer` + `AtomicReference`/`AtomicBoolean` para capturar interacciones, y
  reflection sobre la implementación: todo eso testea implementación, no comportamiento.
- **Persistencia**: en todo el test hay **una sola llamada a un método de DAO**, la del método bajo
  prueba (esa es la única línea del bloque Act). Si se testea `bookingDao.cancel(id)`, esa es la única
  invocación a un DAO del test: ni `bookingDao.create(...)` para armar el estado previo, ni
  `bookingDao.findById(...)` para verificarlo, ni `userDao.create(...)` para tener el usuario que la
  reserva necesita. Todo lo que haga falta de antemano (un usuario, un tutor, una reserva) se inserta
  con SQL directo vía `JdbcTemplate`, y la verificación consulta el estado real de las tablas con SQL
  (`JdbcTestUtils.countRowsInTableWhere`, `queryForObject`). Es lo que garantiza que el test sea
  realmente unitario y tenga un único motivo de fallo.
- **Prohibido escribir implementaciones propias de las clases bajo prueba o de sus colaboradores**
  (subclases, clases anónimas, stubs "a mano" de DAOs o services, fakes in-memory). El test corre
  contra la implementación productiva real y los dobles son exclusivamente mocks de Mockito. Un test
  que arma su propia versión privada de la clase no prueba nada del producto: **error conceptual
  grave** marcado por la cátedra. Todo test que lo haga se elimina y se reescribe desde cero; no se
  parchea.
- Los tests ejercitan el **mismo código productivo**: prohibido partir un DAO en una variante para
  tests y otra para producción. Las queries que usan features de Postgres necesitan tests que
  realmente las ejecuten.
- Casos múltiples (valores de un enum, variantes de entrada) → `@ParameterizedTest`, no varios asserts
  en un mismo `@Test`.
- Cobertura donde importa: los services con más lógica de dominio, los métodos que mutan estado
  masivamente y toda query con filtros dinámicos.
- Todo test valida lo que su nombre promete, con asserts reales; nunca sólo `assertDoesNotThrow`. Todo
  bug encontrado (en demo o en feedback) recibe un test de regresión.
  - **Prohibido testear lo que está fuera del alcance de la materia o fuera de lo implementado por el
  grupo**: tests de concurrencia, tests sobre la creación del schema (`schema.sql`) y cualquier test
  que ejercite código que no es un DAO o un service productivo propio. Esto no suma nivel: la cátedra
  lee el repo y lo marca como algo que perjudica al grupo por estar por encima (o directamente fuera)
  del nivel esperado en la materia.
- **Mockito con JUnit 5**: `@ExtendWith(MockitoExtension.class)` es el equivalente de
  `MockitoJUnitRunner` que permite que se interpreten `@Mock` e `@InjectMocks`. `@Mock` inicializa ese
  campo con un mock nuevo en cada test (equivalente a reasignar la variable a
  `Mockito.mock(Clase.class)` en un `@BeforeEach`). `@InjectMocks` entiende los `@Autowired` de Spring,
  inyectando en su lugar los mocks creados con `@Mock`.
- **Persistencia sobre base en memoria**: los tests de DAO corren contra una base embebida en memoria
  (HSQLDB u otra), nunca contra la base de Postgres real ni mockeando JDBC (`Connection`, `Statement`,
  `ResultSet`): mockear esas piezas es inviable dado que gran parte del trabajo lo hace internamente
  `jdbcTemplate`. La base en memoria garantiza que cada corrida arranca de cero, sin estado previo.
  Combinar con `@Rollback` (Spring Test) sobre transacciones para que cada test se revierta solo al
  terminar, sin necesidad de cleanup manual.

## Código que no hay que escribir

La cátedra penaliza el código innecesario tanto como el incorrecto. Antes de agregar una clase,
preguntarse si el framework ya lo resuelve:

- No reimplementar lo que Spring ya provee: conversión de tipos de parámetros, validación de entrada,
  remember-me, correlación de logs, acceso al usuario en la vista, negociación de contenido.
- Sin clases gigantes ni métodos largos: si una clase pasa las ~300 líneas o un método las ~30, se
  parte. Los helpers estáticos y los DTOs sueltos dentro de un service son señal de que falta una
  abstracción o de que sobra código.
- Sin dos clases idénticas para casos análogos (dos DAOs de tokens iguales son uno solo, parametrizado).
- Nombres agnósticos del canal y de la implementación: `VerificationTokenService`, no
  `EmailVerificationTokenService`.
- Sin código muerto, sin features a medias expuestas en la UI (estados inalcanzables, botones que no
  hacen nada), sin magic numbers, sin strings mágicos como contrato entre capas.
- Las respuestas son HTML por MVC: nada de endpoints que devuelvan protocolos inventados en un string.

## UX mínima esperada (checklist de demo)

- Mensajes coherentes con el comportamiento real (si hay auto-login tras verificar, el mensaje no
  puede decir "iniciá sesión").
- Call to action en todo estado vacío: si el usuario no tiene nada, la pantalla le dice qué hacer.
- Confirmación para acciones destructivas o terminales (eliminar, cancelar, dar de baja).
- Al fallar un submit, se conserva el contexto: tab seleccionada, valores ya cargados, filtros activos.
- No pedir datos que ya se conocen de un usuario logueado.
- Formatos consistentes y localizados: números, montos, fechas y horas (con AM/PM o "hs").
- Paginación completa (anterior/siguiente, tamaño de página) y tolerante a valores inválidos.
- Los flujos con archivos permiten subirlos desde la propia página; nada que obligue a salir del sitio.
- Todos los textos traducidos en ambos idiomas, incluidos errores y mails.
- Recorrer la aplicación entera, en los dos idiomas y con inputs inválidos, **48 h antes** de cada
  demo.

## Proceso de equipo y git

- **Todos** los integrantes tienen commits de código significativos: la cátedra audita commits y
  contribuciones individuales, y puede evaluar de forma individual.
- Commits chicos y descriptivos. Se trabaja en ramas y se mergea con revisión cruzada de otro
  integrante, que revisa contra este archivo (capas, N+1, escapes, i18n, tests).
- El `.gitignore` correcto existe desde el primer commit (`target/`, `*.war`, `.idea/`, `.vscode/`,
  properties con secretos).
- Rotar quién toca cada capa: que el conocimiento no quede en silos, porque en la demo pregunta la
  cátedra, no el autor.
- Una historia está terminada cuando: cumple las reglas de este archivo, tiene tests, está traducida,
  fue revisada por otro integrante y se probó en el servidor de la cátedra.
- Se despliega al servidor desde temprano y seguido, no la noche antes.

## Entrega (checklist bloqueante)

Antes de mandar el mail con el hash, en este orden:

1. `git clone` limpio del commit exacto a entregar → `mvn clean package` compila y pasa los tests.
2. Deploy de **ese mismo WAR** en el servidor de la cátedra + smoke test de todos los flujos
   principales. Hash entregado ≡ código deployado.
3. Base vacía + deploy → se crean todas las tablas y la app funciona de punta a punta.
4. Los seis requisitos obligatorios del enunciado, verificados uno por uno en el deploy.
5. `README.md` con credenciales de al menos un usuario por cada nivel de acceso.
6. Sin archivos innecesarios en el repo (ver Maven), sin secretos versionados.
7. Seguimiento al día en la herramienta de la cátedra (historias priorizadas, iteración cerrada).
8. Recién entonces se manda el hash. Después del envío, freeze: cualquier cambio implica nuevo commit,
   nuevo deploy y nuevo hash.

## Errores no recuperables

Reprueban el trabajo práctico sin posibilidad de recuperación:

- No presentarse a una demo de fin de iteración, o no tener cambios para mostrar.
- No cumplir los requerimientos técnicos del enunciado (stack, capas, JSP sin código Java, JDBC,
  PostgreSQL, Maven).
- Inconsistencia entre el hash entregado y el código deployado.
