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

## La aplicación y su stack

Parla es una aplicación web para reservar clases con tutores de idiomas; un mismo usuario puede ser
estudiante y tutor a la vez.

- **Java 21**, arquitectura en capas según **DDD**, inyección de dependencias con **Spring**.
- Web: **Spring Web MVC** (Front Controller) con vistas **JSP + JSTL**, y **Spring Security**.
- Persistencia: **JPA/Hibernate** sobre **PostgreSQL**. **Thymeleaf** sólo para los templates de mail.
- Build: **Maven** multi-módulo. `mvn clean package` produce un WAR que, deployado contra una base vacía
  con permisos, crea sus tablas y funciona.

El stack es una decisión fija: no se introducen frameworks alternativos (Spring Boot, otro motor de
vistas) sin una decisión explícita del equipo, porque todas las convenciones de este documento
lo asumen.

Hay capacidades transversales que todo cambio tiene que preservar, cada una explicada en su sección:
niveles de acceso por roles, la app entera en dos idiomas, logging por niveles, mails transaccionales en
el idioma del destinatario, búsqueda con filtros combinables paginada en SQL, y upload y servido de
imágenes.

## Idioma del código

Todo lo que es código está en inglés: clases, métodos, variables, constantes, paquetes, tablas y
columnas, paths de URL y parámetros de request (`/new-tutor`, `?query=`), branches, commits y PRs.
También los comentarios y el Javadoc; un archivo no mezcla idiomas y no hay spanglish
(`getTutorDisponibilidad`). Es el idioma del framework, de las librerías y de su documentación: con un
único idioma cada concepto tiene un solo nombre, y nadie tiene que adivinar cómo se llama algo.

El texto que ve el usuario no vive en el código sino en los bundles de i18n (ver Internacionalización).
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
 └─ webapp (war)            → service-contracts, model, services (runtime)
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
- `webapp`: todo lo que es HTTP: controllers, forms, validadores, configuración (incluida la de
  seguridad) y JSP.

Cada capa compila sólo contra los **contratos** de la de abajo; la implementación entra con scope
`runtime`, para que Spring la encuentre al arrancar sin que ningún código pueda depender de ella. Así la
persistencia puede cambiar de implementación sin tocar los services y, sobre todo, la web **no puede
saltearse los services**: un controller, filtro o configuración que fuera directo a un DAO se saltearía
las transacciones, validaciones, reglas y notificaciones que viven en el service. Si un filtro o la
configuración de seguridad necesitan datos, consumen un service. Por lo mismo, `services` compila contra
`persistence-contracts`, nunca contra `persistence`.

`WebConfig` es el punto de composición: el único lugar que conoce el entorno, y por eso donde se definen
el `DataSource`, el transaction manager, el mail sender y el resto de la infraestructura (no puede vivir
en `persistence`, cuyos tests arman su propio `DataSource`). Es la única razón por la que `webapp` ve
`spring-jdbc`, `spring-orm` y la API de JPA (no Hibernate): ninguna clase de la web ejecuta SQL ni usa un
`EntityManager`. El nombre de cada paquete se corresponde con su path
en disco.

## Controllers (capa web)

Un controller es la fachada de la aplicación hacia HTTP. Su trabajo es traducir: recibe un request que
Spring ya convirtió y validó, delega en los services lo que ese request necesita y **arma la vista** con
lo que obtuvo (el `ModelAndView` o el redirect). Es delgado porque no le corresponde decidir nada del
negocio: la lógica que viviera en un controller sólo la ejecutaría ese endpoint, quedaría fuera de la
transacción del service y no la podría reutilizar otro punto de entrada (otro controller, la tarea
programada que expira reservas).

**La cantidad de llamadas a services no es el criterio.** Un handler hace las que necesite para armar su
vista: la página de un tutor pide el tutor con su calendario, sus reseñas paginadas y si el visitante
puede reseñarlo; un formulario pide además los catálogos de sus selects (como la lista de barrios). En
un GET también puede pasar que una lectura necesite un dato de otra para traer la siguiente pieza de la
pantalla, y eso no es un problema. Juntar llamadas en un método de service o en un objeto contenedor
"para que sea una sola llamada" no resuelve nada y acopla el service a una pantalla.

Lo que está mal es que el controller tenga **lógica de negocio**, con especial cuidado en los POST y
DELETE, que son los que cambian el estado:

- **Una acción es una operación del service.** Si crear algo implica agregarle sus partes, o si
  modificar una entidad depende de su estado actual, lo resuelve un único método del service, atómico,
  que lanza una excepción de dominio si el recurso no existe o el estado no lo permite. Repartida en el
  controller ("primero busco, después actúo"), la regla queda en la web y la operación se parte en
  varias transacciones: si la segunda falla, la primera ya quedó commiteada.
- **Las decisiones del dominio no se toman en la web**: qué datos usa una operación, si está permitida,
  qué criterio aplica. Por ejemplo, armar el criterio de "tutores para vos" a partir de los idiomas que
  estudia el usuario es una regla del negocio: el controller le pasa al service quién es el usuario y el
  service arma el criterio.

Usar el resultado de una operación para armar la respuesta (elegir la vista o el redirect, refrescar el
principal de la sesión) es justamente el trabajo del controller. Del mismo modo, un `if` que decide qué
vista renderizar o re-muestra un form con errores es del controller; un `if` que decide algo del
dominio, no.

Tampoco le corresponde al controller:

- **Chequear acceso** (rol, login, ownership): es de Spring Security (ver abajo).
- **Parsear, validar o normalizar inputs a mano**: Spring convierte los parámetros tipados (enums,
  números, ids, fechas) y Bean Validation (`@Valid` + validators propios) valida los forms; repetirlo a
  mano duplica ese trabajo y produce errores inconsistentes (un 500 donde correspondía un 400). La
  normalización simple vive en los getters del form.
- **Decidir el status HTTP** inspeccionando lo que devolvió el service: los errores son excepciones de
  dominio que `GlobalExceptionHandler` mapea en un solo lugar, así cada handler escribe sólo el camino
  feliz y el mismo error se responde igual en toda la app. Parámetro inválido (página negativa, id
  malformado) → 400; recurso inexistente → 404. Las excepciones llevan los datos del recurso como campos
  propios: nunca se parsea su mensaje, ni se le muestra al usuario el mensaje crudo de una excepción
  interna (filtra detalles de implementación y no está traducido).

A la inversa, la navegación es del controller: el service no sabe que existe HTTP, así que nunca decide a
dónde se redirige.

Otras piezas de la capa web:

- El usuario actual lo resuelve un único `@ControllerAdvice` (`CurrentUserAdvice`, atributo
  `currentUser`): un solo lugar lee el principal, sin casts de `getPrincipal()` repartidos. La única
  otra lectura es la del `LocaleResolver`, que necesita la zona del usuario antes de que corra cualquier
  advice.
- Si varios handlers renderizan la misma vista (el GET y los POST que fallan validación), su armado se
  extrae a un componente web compartido (como `TutorDetailView`) en lugar de duplicarse.
- Después de un POST exitoso se redirige (Post/Redirect/Get), para que recargar no reenvíe la acción. Si
  la validación falla, se re-renderiza la vista con el form ya bindeado: el usuario no pierde lo que
  cargó.

## Spring Security

Spring Security responde dos preguntas: quién es el usuario (autenticación) y qué puede hacer
(autorización). Todas las decisiones de acceso viven en esa capa, en un lugar que se puede auditar: las
reglas por URL (rol, autenticado, anónimo) en `WebAuthConfig`, y el ownership de un recurso concreto
("¿esta reserva es tuya?") en `PawPermissionEvaluator`, el único componente que sabe responderlo. Si cada
controller o service chequeara acceso por su cuenta, alcanzaría con olvidarlo en un endpoint para abrir
un agujero, y no habría forma de ver de un vistazo quién puede hacer qué.

Acceso no es lo mismo que regla de negocio: "sólo el estudiante de una reserva puede cancelarla como
estudiante" es acceso (seguridad); "una clase que ya pasó no se puede cancelar" o "sólo reseña quien tuvo
una clase completada con el tutor" son reglas del dominio (service, con su excepción).

- Los roles agrupan operaciones afines, no "tipos de usuario": un usuario puede tener varios (es
  estudiante y tutor a la vez).
- Una cuenta sin verificar inicia sesión igual, pero su principal lleva sólo la autoridad `UNVERIFIED`,
  sin sus roles, y las reglas de `WebAuthConfig` deciden qué alcanza: lo público, igual que un anónimo,
  y las páginas de verificación. Restringirla desde un interceptor o filtro propio sería una segunda
  lista de rutas, que diverge de la de seguridad.
- El default es cerrado: cada endpoint tiene su regla explícita, y uno nuevo que nadie configuró no queda
  abierto (nunca `anyRequest().permitAll()` con excepciones sueltas). Un GET y su POST tienen la misma
  protección: proteger el formulario no protege la acción, que se puede invocar directo.
- El service no re-chequea lo que la seguridad ya garantizó: serían dos fuentes de verdad que se
  desincronizan, y una query extra por request.
- Passwords con `BCryptPasswordEncoder` (hash lento y con salt: una filtración de la base no expone los
  passwords), el mismo encoder al autenticar y al crear o cambiar un password.
- `rememberMe()` con una key fuerte externalizada, nunca en el repo ni como default: la key firma las
  cookies, y conocerla permite forjar la sesión de cualquier usuario.
- Las acciones se autorizan contra el **usuario autenticado**, nunca contra un token en un link de mail:
  los links se reenvían y quedan en historiales y logs. Los tokens de verificación y de reset de password
  sirven sólo para eso, son de un solo uso y vencen.
- Login automático tras registrarse o resetear el password, invalidando la sesión anterior (evita
  session fixation). Si el login interceptó una acción, al terminar se vuelve a esa acción, no al home.
  Tras un reset, la sesión que resulta es la de la cuenta dueña del token, aunque en ese browser hubiera
  otro usuario logueado: el token prueba el control de ese mail, es de un solo uso y vence, así que es el
  comportamiento esperado y no un cambio de cuenta indebido.
- Verificar la cuenta inicia sesión automáticamente, con el mismo mecanismo que el login automático tras
  resetear el password (`SessionPrincipalRefresher.signIn`, que rota el id de sesión si ya había una),
  aunque no es el mismo caso: `/reset-password` es `.anonymous()` y nunca pisa una sesión ajena, mientras
  que `/verify-email` es `permitAll()`, así que si en ese browser había otra cuenta logueada, la sesión
  pasa a ser la de la cuenta recién verificada. Es una decisión consciente, no un descuido: entrar al link
  prueba el control del mail, no de la password de esa cuenta (quien registró la cuenta elige esa
  password), así que alguien que verifica una cuenta registrada por otra persona con su mail queda
  logueado con una password que no conoce y que esa otra persona sí conoce. Se acepta ese costo a cambio
  de no pedir un login aparte después de ya haber probado el mail.
- Reenviar el mail de verificación a una cuenta ya verificada (por ejemplo, volviendo atrás a una página
  vieja) cierra la sesión: lo que el browser tenía cargado no es el estado real, y forzar un login nuevo
  hace que lea la cuenta como corresponde.
- Se acepta que la app revele si un email tiene cuenta: en Parla eso no es un dato sensible, y ocultarlo
  en el registro obligaría a resolver por mail un flujo que hoy responde en la pantalla. El registro
  rechaza un email ya usado con un mensaje genérico y traducido ("Intenta con otro email"), sin nombrar
  la cuenta existente. Donde ocultarlo no cuesta nada, no se revela: el reset de password responde lo
  mismo exista o no la cuenta, y el login da el mismo error para email inexistente y password incorrecto.
- Deshabilitar o banear un usuario corta sus sesiones activas, no sólo sus próximos logins.
- Los recursos estáticos se excluyen con `web.ignoring()` (ni pasan por la cadena de filtros), no con
  `permitAll()`. `invalidSessionUrl` configurado.
- Mostrar u ocultar según el rol se resuelve en la vista con la taglib de seguridad; ocultar un botón es
  UX, la protección real es la regla del endpoint.

## Services

El service es la API de la aplicación: cada método público es un caso de uso completo, y es lo que
invoca cualquier punto de entrada (un controller, una tarea `@Scheduled`) para obtener el mismo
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
  web necesita distinguirlas para responder 404, 400 o un mensaje traducido, y una excepción genérica es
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
  viajan juntos desde el DAO hasta el service y la vista. No se devuelven `List` sueltas con el total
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
- Búsqueda y filtros van en un único `<form method="get">`: la URL queda compartible y navegable con
  atrás/adelante, y el browser hace el encoding. La paginación conserva los filtros activos.
- Una página inválida o fuera de rango responde 400 o la primera página, nunca 500: es input del usuario.

## Imágenes y archivos

- Los bytes viven en su propia tabla, con su propio DAO; las entidades guardan sólo el id. Así ningún
  listado carga binarios.
- Se sirven por un endpoint dedicado, con el `Content-Type` correcto y **404** si no existen. El fallback
  (un avatar genérico) lo decide la vista: un 200 con un placeholder esconde que el dato falta.
- Tipo y tamaño se validan en el form con un custom validator, para que el error se muestre como
  cualquier otro error de validación. El formato real se detecta por los bytes (el `Content-Type` que
  manda el cliente no es confiable), y eso es trabajo técnico de la web: lo hace una única
  implementación en `webapp` (`FileFormat`), que usan los validators y los getters del form; cada
  validator declara qué formatos acepta (la foto de perfil, sólo imágenes; un certificado, también
  PDF). Así el archivo se rechaza apenas llega el request, y el service recibe el archivo con su
  content type ya resuelto (`FileContentDTO`) y lo guarda tal cual. Todo flujo que suba archivos pasa
  por uno de esos validators.
- El límite de upload también se configura en el `MultipartResolver`: sin él, un request enorme se lee
  entero a memoria antes de que corra cualquier validación. Excederlo se informa como un error de
  validación, no como un 500. Por eso el límite del resolver queda con margen por encima del de los
  validators: si fueran iguales, el resolver cortaría el request antes de que exista el form, y un
  archivo apenas más grande de lo permitido terminaría en una página de error, con todo lo cargado
  perdido, en vez de volver como error de su campo.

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
  Llevarlo a la zona y al formato del usuario es trabajo de la vista.
- Las entidades alcanzan para la vista: no se crean DTOs que copian una entidad campo por campo (código
  duplicado que hay que mantener sincronizado, y se pierde la navegación con EL). Un objeto compuesto es
  legítimo cuando representa un concepto del dominio (el calendario de reservas de un tutor, un resultado
  de recomendación); no lo es si sólo empaqueta respuestas independientes para devolverlas en una
  llamada.

## Vistas (JSP)

La vista sólo presenta: recibe el modelo y lo renderiza.

- Sin código Java (scriptlets): la lógica en una JSP no se puede testear ni reutilizar, y mezcla capas.
  JSTL estándar (`http://java.sun.com/jsp/jstl/core`) y tags propios (`WEB-INF/tags`) para lo que se
  repite.
- **Todo valor dinámico se escapa** con `<c:out>`/`escapeXml`, también dentro de atributos (`title`,
  `value`, `alt`, `style`): cualquier texto que cargó un usuario (un nombre, una presentación, una reseña)
  puede traer HTML o JavaScript, y sin escape es XSS.
- Todo texto visible sale de los bundles vía `<spring:message>`: títulos, labels, hints, `aria-label`s,
  errores y valores de enums. Un texto hardcodeado aparece en un solo idioma. Nunca quedan placeholders
  sin interpolar (`{0}`).
- URLs con `<c:url>`/`<c:param>`, que agregan el context path y hacen el encoding; una query string
  armada a mano se rompe con caracteres especiales.
- Lo que depende del rol se resuelve con la taglib de Spring Security, que consulta la misma
  autenticación que la configuración de seguridad, en vez de con flags calculados en Java.
- Los textos de pantalla se resuelven en la vista; controllers y services no usan
  `messageSource.getMessage(...)` para eso.
- Todas las páginas comparten header y footer (`navbar.tag`, `footer.tag`) y marcan la sección activa.

## Internacionalización

- La app entera está en dos idiomas (español e inglés): pantallas, mails, mensajes de error,
  `aria-label`s y valores de enums visibles. Todo texto sale de un bundle y existe en los dos.
- El idioma y la zona horaria del request los resuelve un único `LocaleResolver`
  (`ViewerLocaleContextResolver`). Con sesión, son los del perfil: el idioma elegido ahí es el de la
  página y el de los mails, así que el usuario ve un solo idioma sin importar lo que pida su browser.
  Sin sesión, el idioma se negocia con el browser (`Accept-Language`), y una cuenta nueva arranca con
  ese idioma. No se elige por query param, que se pierde en la siguiente navegación.
- Para la zona horaria, sin sesión se usa la que el browser reporta en una cookie; si no, la de por
  defecto.
  HTTP no informa la zona, y sin un resolver que la dé Spring usa la de la JVM, así que la página se
  vería en el reloj del servidor. Los controllers la reciben como `ZoneId`: la grilla que se muestra y
  la reserva que se envía se leen con la misma zona.
- Los mails no tienen un request del cual tomar el idioma: usan el locale y la zona horaria guardados en
  el perfil del destinatario (ver Mails).
- Números, montos, fechas y horas se formatean según el locale, con el mismo criterio en toda la app.
- Cada bundle vive con la funcionalidad que lo usa: el de las vistas en `webapp/src/main/resources`; los
  templates de mail, junto con sus bundles, en `services/src/main/resources`.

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
- Los links apuntan a la acción concreta (no al home) y se arman con la property `app.base-url`, nunca
  desde `HttpServletRequest`: el header `Host` lo controla el cliente (Host header injection). No llevan
  tokens que den sesión, salvo el login automático que resulta de resetear el password o de verificar la
  cuenta (ver Spring Security).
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

- Credenciales de base y de mail y la key de remember-me se leen de properties externas o variables de
  entorno; **nunca** están en el repo, ni siquiera como valor por defecto. Lo que entra a git queda en la
  historia para siempre, y un default hace que un entorno mal configurado arranque igual, con un secreto
  conocido.
- La configuración de test está separada de la productiva y no la pisa.
- El `README.md` documenta cómo levantar el entorno y con qué usuario probar cada nivel de acceso.

## Tests

**Qué se testea.** `persistence` (las queries) y `services` (la lógica de negocio): ahí está casi todo lo
que puede fallar. La capa web es delgada por diseño y no lleva tests automatizados (`@WebMvcTest`,
`MockMvc`, end-to-end): lo que vale la pena testear de un request ya vive en el service que invoca, y la
web se verifica recorriendo la app. Se testea código propio, no el framework ni las librerías (que Spring
bindee un form, que el schema se cree: si el schema estuviera mal, los tests de DAO ya fallarían). No se
escriben tests de concurrencia con threads compitiendo: son no deterministas (que pasen no prueba que no
haya una race condition, y uno que falla de a ratos le quita confianza a toda la suite); la correctitud
concurrente se garantiza por diseño, con constraints, locks y upserts.

**Un test, un motivo de falla.** Cada test tiene tres bloques separados por una línea en blanco y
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

**Los dobles son mocks de Mockito y la clase bajo prueba es la productiva.** Nada de subclases, clases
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

- No se reimplementa lo que Spring ya provee: conversión de parámetros, validación, remember-me, acceso
  al usuario en la vista, negociación de locale y de contenido.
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
- Las respuestas son HTML por MVC: nada de endpoints que devuelvan un protocolo inventado dentro de un
  string.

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
- Un solo framework de test, JUnit 5: un test de JUnit 4 mezclado no falla, simplemente no corre (la
  plataforma de JUnit 5 lo ignora sin el motor vintage).
- Cada módulo declara sólo lo que usa; sin properties duplicadas con nombres parecidos.
- El repo contiene fuente, no resultados ni archivos personales: nada de `target/`, `.war`, archivos de
  IDE (`.idea`, `.vscode`), datasets, PDFs ni planes de agente. Lo generado se reconstruye y sólo agrega
  ruido y conflictos. El `.gitignore` cubre todo eso, incluidas las properties con secretos.

## Proceso de equipo

- Una historia está terminada cuando sigue este documento, tiene tests, está traducida, fue revisada y se
  probó deployada.-

## Decisiones no obvias

- `UserService.isPasswordEmpty` reconoce a los usuarios migrados de una versión anterior que quedaron con
  password vacío (su hash corresponde al string vacío; no es un chequeo de `null`), para dejarlos entrar y
  pedirles que lo cambien: `TutorController` lo expone para que el listado de tutores muestre el modal de
  "cambiá tu password". No es un chequeo general de "¿tiene password?" ni reemplaza la validación de
  credenciales.
