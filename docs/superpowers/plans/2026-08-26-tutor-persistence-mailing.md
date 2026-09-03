# Persistencia de tutores + mailing de bienvenida — Plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reemplazar los stubs de `TutorDao`/`UserDao`/`TutorServiceImpl` por persistencia JDBC real (alta de tutor: `users` + `tutor_profiles` + `tutor_languages`), y mandar un mail de bienvenida al tutor cuando su perfil se publica.

**Architecture:** `TutorController` (ya existe, `POST /tutor-register`) pasa a llamar a `TutorService.createTutor(...)`, que orquesta `UserService.createUser(...)` (crea la fila en `users`) y `TutorDao.createTutor(...)` (crea `tutor_profiles` + `tutor_languages`) dentro de una única transacción, y dispara `NotificationService.notifyTutorProfilePublished(...)` (`@Async`, manda el mail en el locale del tutor). La configuración de `DataSource`/`TransactionManager`/schema-init se muda de `WebConfig` (webapp) a un `PersistenceConfig` nuevo en el módulo `persistence`, porque hoy vive en la capa equivocada y arrastra `spring-jdbc`/`postgresql` a `webapp` en contra de las reglas del proyecto.

**Tech Stack:** Java 21, Spring 5.3 (`spring-jdbc`, `spring-tx`, `spring-context-support`), JUnit 5 + Mockito, HSQLDB (modo sintaxis Postgres, solo tests), PostgreSQL (runtime), `com.sun.mail:javax.mail` + `JavaMailSenderImpl`.

**Spec:** `paw-2026b-02/AGENTS.md` (reglas de capas, servicios, persistencia, mailing).

## Global Constraints

- `webapp` nunca depende de `persistence`, `persistence-contracts` ni `spring-jdbc`; de `services` solo con scope `runtime`. (AGENTS.md, "Módulos y dependencias")
- Cada service usa **su** DAO; para otras entidades depende de otros **services**, nunca de DAOs ajenos. (AGENTS.md, "Services")
- `@Transactional` en toda escritura; `@Transactional(readOnly = true)` en toda lectura. (AGENTS.md, "Services")
- **Exclusividad de tabla por DAO**: cada tabla la escribe un único DAO. (AGENTS.md, "Persistencia (JDBC)")
- Parámetros siempre bindeados (nombrados o posicionales); nunca concatenados al SQL. (AGENTS.md, "Persistencia (JDBC)")
- Tests de servicio: unitarios puros, mockeando DAOs/services colaboradores. Prohibido `Mockito.verify()`; se testea comportamiento expuesto (valor devuelto, estado, excepciones). (AGENTS.md, "Tests")
- Tests de persistencia: setup con SQL directo, verificación contra el estado real de las tablas; nunca usar métodos del propio DAO para preparar o verificar. (AGENTS.md, "Tests")
- Credenciales de base y de mail se leen de properties externas o variables de entorno; nunca en el repo, ni como default. (AGENTS.md, "Configuración y secretos")
- El executor async se configura con `setWaitForTasksToCompleteOnShutdown(true)` y un `RejectedExecutionHandler`. (AGENTS.md, "i18n y mails")
- Los mails se envían en el locale del **destinatario**, nunca vía `LocaleContextHolder` en un contexto async. (AGENTS.md, "i18n y mails")
- Templates de mail y sus bundles viven juntos en `services`. (AGENTS.md, "i18n y mails")
- Sin magic numbers ni strings mágicos cruzando capas. (AGENTS.md, "Código que no hay que escribir")

**Fuera de alcance de este plan** (para que no se lea como una omisión): wirear `GET /` a la base (sigue usando `DemoTutorData`, requiere agregar `modality`/`address` al schema — es un cambio de vista+schema más grande); reservas de clase (`ReservationService`, tabla `reservations`); Spring Security; i18n de las vistas JSP (acá solo se traduce el mail); upload de imágenes.

---

## File Structure

```
persistence/src/main/java/ar/edu/itba/paw/persistence/
├── config/PersistenceConfig.java     NEW  DataSource + TransactionManager + schema init (movido de WebConfig)
└── jdbc/
    ├── UserDaoJdbc.java              NEW  implementa UserDao
    └── TutorDaoJdbc.java             NEW  implementa TutorDao

persistence/src/test/java/ar/edu/itba/paw/persistence/jdbc/
├── UserDaoJdbcTest.java              NEW
└── TutorDaoJdbcTest.java             NEW

persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/
├── UserDao.java                      MODIFY  agrega createUser(email, name)
└── TutorDao.java                     MODIFY  renombra createUser→createTutor, agrega userId

service-contracts/src/main/java/ar/edu/itba/paw/services/
├── UserService.java                  NEW
├── NotificationService.java          NEW
└── TutorService.java                 MODIFY  createTutor gana name/email, devuelve Tutor, pierde published

services/src/main/java/ar/edu/itba/paw/services/
├── UserServiceImpl.java              NEW
├── NotificationServiceImpl.java      NEW
├── TutorServiceImpl.java             MODIFY  orquesta UserService + TutorDao + NotificationService
└── config/MailConfig.java            NEW  JavaMailSenderImpl + MessageSource + ThreadPoolTaskExecutor

services/src/main/resources/mail/
├── messages.properties               NEW  (es, default)
└── messages_en.properties            NEW

services/src/test/java/ar/edu/itba/paw/services/
├── UserServiceImplTest.java          NEW
├── TutorServiceImplTest.java         NEW
└── NotificationServiceImplTest.java  NEW

model/src/main/java/ar/edu/itba/paw/model/Tutor.java   MODIFY  constructor pasa a public

webapp/pom.xml                                          MODIFY  saca spring-jdbc y postgresql
webapp/src/main/java/ar/edu/itba/paw/webapp/config/WebConfig.java       MODIFY  saca DataSource/tx/init
webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorController.java  MODIFY
webapp/src/main/java/ar/edu/itba/paw/webapp/form/TutorRegisterForm.java      MODIFY  +name +email +minutesPerClass
webapp/src/main/webapp/WEB-INF/views/tutor-register.jsp                     MODIFY
webapp/src/main/resources/application.properties.example                   NEW  (documenta las keys nuevas)

services/pom.xml                                        MODIFY  +junit +mockito +spring-context-support +javax.mail
```

---

## Task 1: Mover la configuración de persistencia fuera de `WebConfig`

Hoy `WebConfig` (módulo `webapp`) define el `DataSource`, el `TransactionManager` y el `DataSourceInitializer`. Eso obliga a `webapp` a depender de `spring-jdbc` y `postgresql`, prohibido por AGENTS.md. Además a la app **le falta `@EnableTransactionManagement`** — sin eso ningún `@Transactional` de los tasks siguientes tendría efecto.

**Files:**
- Create: `persistence/src/main/java/ar/edu/itba/paw/persistence/config/PersistenceConfig.java`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/config/WebConfig.java`
- Modify: `webapp/pom.xml`

**Interfaces:**
- Produces: bean `NamedParameterJdbcTemplate` (mismo tipo y nombre de bean que ya expone `TestPersistenceConfig` para los tests — los DAOs de los tasks siguientes se escriben contra este tipo en ambos casos).

- [ ] **Step 1: Crear `PersistenceConfig`**

```java
package ar.edu.itba.paw.persistence.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.DatabasePopulator;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * DataSource, transacciones e inicialización de schema para produccion.
 * Vive acá (no en webapp/WebConfig) porque webapp tiene prohibido depender
 * de spring-jdbc/postgresql (ver AGENTS.md, Módulos y dependencias).
 *
 * No lleva @ComponentScan propio: WebConfig ya escanea "ar.edu.itba.paw.persistence"
 * (paquete padre), así que agregar otro @ComponentScan acá registraría los mismos
 * @Repository de ar.edu.itba.paw.persistence.jdbc dos veces.
 */
@Configuration
@EnableTransactionManagement
public class PersistenceConfig {

    @Value("${db.url}")
    private String dbUrl;

    @Value("${db.username}")
    private String dbUsername;

    @Value("${db.password}")
    private String dbPassword;

    @Bean
    public DataSource dataSource() {
        final SimpleDriverDataSource dataSource = new SimpleDriverDataSource();
        dataSource.setDriverClass(org.postgresql.Driver.class);
        dataSource.setUrl(dbUrl);
        dataSource.setUsername(dbUsername);
        dataSource.setPassword(dbPassword);
        return dataSource;
    }

    @Bean
    public NamedParameterJdbcTemplate namedParameterJdbcTemplate(final DataSource dataSource) {
        return new NamedParameterJdbcTemplate(dataSource);
    }

    @Bean
    public PlatformTransactionManager transactionManager(final DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    public DataSourceInitializer dataSourceInitializer(final DataSource dataSource) {
        final DataSourceInitializer initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(databasePopulator());
        return initializer;
    }

    private DatabasePopulator databasePopulator() {
        final ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("sql/schema.sql"));
        return populator;
    }
}
```

- [ ] **Step 2: Vaciar `WebConfig`**

Dejar solo el `viewResolver` y el `@PropertySource` (sigue haciendo falta: es lo que carga `db.*` en el `Environment` compartido, que `PersistenceConfig` lee vía `@Value`).

```java
package ar.edu.itba.paw.webapp.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import org.springframework.web.servlet.view.JstlView;
import org.springframework.context.annotation.Bean;

@EnableWebMvc
@ComponentScan({
    "ar.edu.itba.paw.webapp.controller",
    "ar.edu.itba.paw.services",
    "ar.edu.itba.paw.persistence"
})
@Configuration
@PropertySource("classpath:application.properties")
public class WebConfig {

    @Bean
    public ViewResolver viewResolver() {
        final InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setViewClass(JstlView.class);
        viewResolver.setPrefix("/WEB-INF/views/");
        viewResolver.setSuffix(".jsp");
        return viewResolver;
    }
}
```

- [ ] **Step 3: Sacar `spring-jdbc` y `postgresql` de `webapp/pom.xml`**

Borrar estos dos bloques de `webapp/pom.xml` (siguen llegando en runtime, transitivos vía `services` → `persistence`, que sí los declara):

```xml
<dependency>
  <groupId>org.springframework</groupId>
  <artifactId>spring-jdbc</artifactId>
</dependency>
```
```xml
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
</dependency>
```

- [ ] **Step 4: Verificar que compila y que no rompió nada existente**

Run: `mvn -pl persistence,webapp -am compile`
Expected: `BUILD SUCCESS`

Run: `mvn -pl persistence test -Dtest=SchemaCreationTest`
Expected: `BUILD SUCCESS` (este test usa `TestPersistenceConfig`, no `PersistenceConfig`, así que no debería haberse tocado — correrlo confirma que el módulo `persistence` sigue sano).

- [ ] **Step 5: Commit**

```bash
git add persistence/src/main/java/ar/edu/itba/paw/persistence/config/PersistenceConfig.java \
        webapp/src/main/java/ar/edu/itba/paw/webapp/config/WebConfig.java \
        webapp/pom.xml
git commit -m "refactor: mover DataSource/tx/schema-init de webapp a persistence"
```

---

## Task 2: `UserDao` real (JDBC)

**Files:**
- Modify: `persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/UserDao.java`
- Create: `persistence/src/main/java/ar/edu/itba/paw/persistence/jdbc/UserDaoJdbc.java`
- Test: `persistence/src/test/java/ar/edu/itba/paw/persistence/jdbc/UserDaoJdbcTest.java`

**Interfaces:**
- Produces: `UserDao.createUser(String email, String name) → User` (id generado, `locale="es"`, `password=null`, `description=null`). Lo consume `UserServiceImpl` en el Task 3.

- [ ] **Step 1: Escribir el test (falla: `UserDao` no tiene el método)**

```java
package ar.edu.itba.paw.persistence.jdbc;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.UserDao;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional // rollback automático al final de cada test: aísla los tests entre sí
class UserDaoJdbcTest {

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    private UserDao userDao;

    @Test
    void createUserInsertsRowAndReturnsGeneratedId() {
        final User created = userDao.createUser("diego.ferran@mail.com", "Diego Ferrán");

        assertNotNull(created.getUserId());
        assertEquals("diego.ferran@mail.com", created.getEmail());
        assertEquals("Diego Ferrán", created.getName());
        assertEquals("es", created.getLocale());

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT email, name, locale FROM users WHERE user_id = ?", created.getUserId());
        assertEquals("diego.ferran@mail.com", row.get("email"));
        assertEquals("Diego Ferrán", row.get("name"));
        assertEquals("es", row.get("locale"));
    }
}
```

- [ ] **Step 2: Correr el test y confirmar que falla**

Run: `mvn -pl persistence -am test -Dtest=UserDaoJdbcTest`
Expected: `COMPILATION ERROR` — `UserDao` no declara `createUser`, y no hay ningún bean `UserDao` para inyectar.

- [ ] **Step 3: Agregar el método al contrato**

```java
package ar.edu.itba.paw.persistence;

import ar.edu.itba.paw.model.User;

public interface UserDao {

    /** Inserta un usuario nuevo. Locale por defecto "es" (no hay selector de idioma todavía). */
    User createUser(String email, String name);
}
```

- [ ] **Step 4: Implementar `UserDaoJdbc`**

```java
package ar.edu.itba.paw.persistence.jdbc;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.UserDao;

@Repository
public class UserDaoJdbc implements UserDao {

    private static final String DEFAULT_LOCALE = "es";

    private final SimpleJdbcInsert insert;

    @Autowired
    public UserDaoJdbc(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.insert = new SimpleJdbcInsert(jdbcTemplate.getJdbcOperations())
                .withTableName("users")
                .usingGeneratedKeyColumns("user_id");
    }

    @Override
    public User createUser(final String email, final String name) {
        final Map<String, Object> params = new HashMap<>();
        params.put("email", email);
        params.put("name", name);
        params.put("locale", DEFAULT_LOCALE);

        final Number generatedId = insert.executeAndReturnKey(params);
        return new User(generatedId.longValue(), email, null, name, null, DEFAULT_LOCALE, OffsetDateTime.now());
    }
}
```

- [ ] **Step 5: Correr el test y confirmar que pasa**

Run: `mvn -pl persistence -am test -Dtest=UserDaoJdbcTest`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/UserDao.java \
        persistence/src/main/java/ar/edu/itba/paw/persistence/jdbc/UserDaoJdbc.java \
        persistence/src/test/java/ar/edu/itba/paw/persistence/jdbc/UserDaoJdbcTest.java
git commit -m "feat: implementar UserDao con JDBC"
```

---

## Task 3: `UserService`

**Files:**
- Create: `service-contracts/src/main/java/ar/edu/itba/paw/services/UserService.java`
- Create: `services/src/main/java/ar/edu/itba/paw/services/UserServiceImpl.java`
- Test: `services/src/test/java/ar/edu/itba/paw/services/UserServiceImplTest.java`
- Modify: `services/pom.xml` (agrega JUnit + Mockito: el módulo no tiene tests todavía)

**Interfaces:**
- Consumes: `UserDao.createUser(String, String) → User` (Task 2).
- Produces: `UserService.createUser(String email, String name) → User`. Lo consume `TutorServiceImpl` en el Task 6.

- [ ] **Step 1: Agregar JUnit + Mockito a `services/pom.xml`**

Agregar dentro de `<dependencies>` (versión y scope ya vienen del `dependencyManagement` del pom padre, no se repiten acá):

```xml
<dependency>
  <groupId>org.junit.jupiter</groupId>
  <artifactId>junit-jupiter</artifactId>
</dependency>
<dependency>
  <groupId>org.mockito</groupId>
  <artifactId>mockito-junit-jupiter</artifactId>
</dependency>
```

- [ ] **Step 2: Escribir el test (falla: no existen ni la interfaz ni la clase)**

```java
package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.UserDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserDao userDao;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void createUserReturnsWhatDaoCreated() {
        final User created = new User(3L, "ana.gomez@mail.com", null, "Ana Gómez", null, "es", OffsetDateTime.now());
        when(userDao.createUser("ana.gomez@mail.com", "Ana Gómez")).thenReturn(created);

        final User result = userService.createUser("ana.gomez@mail.com", "Ana Gómez");

        assertEquals(3L, result.getUserId());
        assertEquals("ana.gomez@mail.com", result.getEmail());
        assertEquals("Ana Gómez", result.getName());
    }
}
```

- [ ] **Step 3: Correr el test y confirmar que falla**

Run: `mvn -pl services -am test -Dtest=UserServiceImplTest`
Expected: `COMPILATION ERROR` — no existen `UserService` ni `UserServiceImpl`.

- [ ] **Step 4: Crear la interfaz**

```java
package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.User;

public interface UserService {
    User createUser(String email, String name);
}
```

- [ ] **Step 5: Implementar el service**

```java
package ar.edu.itba.paw.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.UserDao;

@Service
public class UserServiceImpl implements UserService {

    private final UserDao userDao;

    @Autowired
    public UserServiceImpl(final UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    @Transactional
    public User createUser(final String email, final String name) {
        return userDao.createUser(email, name);
    }
}
```

- [ ] **Step 6: Correr el test y confirmar que pasa**

Run: `mvn -pl services -am test -Dtest=UserServiceImplTest`
Expected: `BUILD SUCCESS`

- [ ] **Step 7: Commit**

```bash
git add services/pom.xml \
        service-contracts/src/main/java/ar/edu/itba/paw/services/UserService.java \
        services/src/main/java/ar/edu/itba/paw/services/UserServiceImpl.java \
        services/src/test/java/ar/edu/itba/paw/services/UserServiceImplTest.java
git commit -m "feat: agregar UserService"
```

---

## Task 4: Arreglar el contrato de `TutorDao`

Hoy `TutorDao.createUser(...)` está mal nombrado (crea un tutor, no un usuario) y no recibe el id del usuario dueño del perfil — imposible de implementar contra el schema real (`tutor_profiles.tutor_id` es FK a `users.user_id`, no autogenerado).

**Files:**
- Modify: `persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/TutorDao.java`

**Interfaces:**
- Produces: `TutorDao.createTutor(long userId, String headline, String presentation, boolean published, short minutesPerClass, List<TutorLanguage> languages) → Tutor`. Lo implementa el Task 5 y lo consume `TutorServiceImpl` en el Task 6.

- [ ] **Step 1: Reescribir la interfaz**

```java
package ar.edu.itba.paw.persistence;

import java.util.List;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;

public interface TutorDao {

    /**
     * Crea el perfil de tutor para un usuario ya existente (userId = tutor_profiles.tutor_id,
     * FK a users.user_id) y sus idiomas. Todo en un solo insert + un batch insert.
     */
    Tutor createTutor(
        long userId,
        String headline,
        String presentation,
        boolean published,
        short minutesPerClass,
        List<TutorLanguage> languages
    );
}
```

- [ ] **Step 2: Confirmar que el módulo compila (el error real aparece en el módulo que la implementa — Task 5)**

Run: `mvn -pl persistence-contracts -am compile`
Expected: `BUILD SUCCESS` (esta interfaz no tiene implementación en este módulo, así que compila sola).

- [ ] **Step 3: Commit**

```bash
git add persistence-contracts/src/main/java/ar/edu/itba/paw/persistence/TutorDao.java
git commit -m "refactor: TutorDao.createUser -> createTutor(userId, ...)"
```

---

## Task 5: `TutorDaoJdbc`

**Files:**
- Modify: `model/src/main/java/ar/edu/itba/paw/model/Tutor.java` (el constructor es `private`: nadie fuera de la clase puede construir un `Tutor`, hay que poder devolver uno desde el DAO)
- Create: `persistence/src/main/java/ar/edu/itba/paw/persistence/jdbc/TutorDaoJdbc.java`
- Test: `persistence/src/test/java/ar/edu/itba/paw/persistence/jdbc/TutorDaoJdbcTest.java`

**Interfaces:**
- Consumes: `TutorDao.createTutor(...)` (Task 4, la firma que hay que implementar).
- Produces: nada nuevo — cierra el contrato del Task 4.

- [ ] **Step 1: Escribir el test (falla: `TutorDaoJdbc` no existe, y aunque existiera, `new Tutor(...)` no compila porque el constructor es privado)**

```java
package ar.edu.itba.paw.persistence.jdbc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.persistence.TutorDao;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TutorDaoJdbcTest {

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    private TutorDao tutorDao;

    /** Setup por SQL directo (nunca con el propio DAO): tutor_profiles necesita un users.user_id existente. */
    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name) VALUES (?, ?)", email, name);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    @Test
    void createTutorInsertsProfileAndLanguages() {
        final long userId = insertUser("sofia.klein@mail.com", "Sofía Klein");
        final List<TutorLanguage> languages = List.of(
                new TutorLanguage(0, userId, "en", ProficiencyLevel.C2, new BigDecimal("11200"), "ARS"));

        final Tutor created = tutorDao.createTutor(
                userId, "IELTS y academic writing", "Preparo para el examen con simulacros.",
                true, (short) 50, languages);

        assertEquals(userId, created.getId());
        assertEquals("IELTS y academic writing", created.getHeadline());

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, published, minutes_per_class FROM tutor_profiles WHERE tutor_id = ?", userId);
        assertEquals("IELTS y academic writing", row.get("headline"));
        assertEquals(Boolean.TRUE, row.get("published"));
        assertEquals((short) 50, ((Number) row.get("minutes_per_class")).shortValue());

        final Integer languageCount = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM tutor_languages WHERE tutor_id = ? AND language_code = ?",
                Integer.class, userId, "en");
        assertEquals(1, languageCount);
    }
}
```

- [ ] **Step 2: Correr el test y confirmar que falla**

Run: `mvn -pl persistence -am test -Dtest=TutorDaoJdbcTest`
Expected: `COMPILATION ERROR` — no existe `TutorDaoJdbc` (ni bean que satisfaga `TutorDao`).

- [ ] **Step 3: Hacer público el constructor de `Tutor`**

En `model/src/main/java/ar/edu/itba/paw/model/Tutor.java`, único cambio:

```java
    private Tutor(
```
pasa a:
```java
    public Tutor(
```

- [ ] **Step 4: Implementar `TutorDaoJdbc`**

```java
package ar.edu.itba.paw.persistence.jdbc;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.persistence.TutorDao;

@Repository
public class TutorDaoJdbc implements TutorDao {

    private static final String INSERT_PROFILE =
            "INSERT INTO tutor_profiles (tutor_id, headline, presentation, published, minutes_per_class) " +
            "VALUES (:tutorId, :headline, :presentation, :published, :minutesPerClass)";

    private static final String INSERT_LANGUAGE =
            "INSERT INTO tutor_languages (tutor_id, language_code, max_level, hourly_rate, currency) " +
            "VALUES (:tutorId, :languageCode, :maxLevel, :hourlyRate, :currency)";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public TutorDaoJdbc(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Tutor createTutor(
            final long userId, final String headline, final String presentation, final boolean published,
            final short minutesPerClass, final List<TutorLanguage> languages
    ) {
        final Map<String, Object> profileParams = new HashMap<>();
        profileParams.put("tutorId", userId);
        profileParams.put("headline", headline);
        profileParams.put("presentation", presentation);
        profileParams.put("published", published);
        profileParams.put("minutesPerClass", minutesPerClass);
        jdbcTemplate.update(INSERT_PROFILE, profileParams);

        if (!languages.isEmpty()) {
            final SqlParameterSource[] batchParams = languages.stream()
                    .map(lang -> new MapSqlParameterSource()
                            .addValue("tutorId", userId)
                            .addValue("languageCode", lang.getLanguageCode())
                            .addValue("maxLevel", lang.getMaxLevel().name())
                            .addValue("hourlyRate", lang.getHourlyRate())
                            .addValue("currency", lang.getCurrency()))
                    .toArray(SqlParameterSource[]::new);
            jdbcTemplate.batchUpdate(INSERT_LANGUAGE, batchParams);
        }

        return new Tutor(userId, headline, presentation, published, minutesPerClass, null,
                LocalDateTime.now(), languages);
    }
}
```

- [ ] **Step 5: Correr el test y confirmar que pasa**

Run: `mvn -pl persistence -am test -Dtest=TutorDaoJdbcTest`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add model/src/main/java/ar/edu/itba/paw/model/Tutor.java \
        persistence/src/main/java/ar/edu/itba/paw/persistence/jdbc/TutorDaoJdbc.java \
        persistence/src/test/java/ar/edu/itba/paw/persistence/jdbc/TutorDaoJdbcTest.java
git commit -m "feat: implementar TutorDao con JDBC"
```

---

## Task 6: `TutorService` real (orquesta `UserService` + `TutorDao`, todavía sin mail)

**Files:**
- Modify: `service-contracts/src/main/java/ar/edu/itba/paw/services/TutorService.java`
- Modify: `services/src/main/java/ar/edu/itba/paw/services/TutorServiceImpl.java`
- Test: `services/src/test/java/ar/edu/itba/paw/services/TutorServiceImplTest.java`

**Interfaces:**
- Consumes: `UserService.createUser(String, String) → User` (Task 3); `TutorDao.createTutor(long, String, String, boolean, short, List<TutorLanguage>) → Tutor` (Task 5).
- Produces: `TutorService.createTutor(String name, String email, String headline, String presentation, short minutesPerClass, List<TutorLanguage> languages) → Tutor`. Lo consume `TutorController` (Task 7) y se le agrega la llamada a `NotificationService` en el Task 10 — no cambia de firma ahí, solo de cuerpo.

- [ ] **Step 1: Escribir el test (falla: la firma vieja no matchea)**

```java
package ar.edu.itba.paw.services;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.TutorDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorServiceImplTest {

    @Mock
    private TutorDao tutorDao;

    @Mock
    private UserService userService;

    @Mock
    private NotificationService notificationService;

    @Test
    void createTutorCreatesUserThenTutorProfile() {
        final TutorServiceImpl tutorService = new TutorServiceImpl(tutorDao, userService, notificationService);

        final User user = new User(7L, "martin.aguirre@mail.com", null, "Martín Aguirre", null, "es", OffsetDateTime.now());
        when(userService.createUser("martin.aguirre@mail.com", "Martín Aguirre")).thenReturn(user);

        final Tutor expectedTutor = new Tutor(7L, "Italiano desde cero", "Clases pacientes y estructuradas.",
                true, (short) 45, null, LocalDateTime.now(), Collections.emptyList());
        when(tutorDao.createTutor(eq(7L), eq("Italiano desde cero"), eq("Clases pacientes y estructuradas."),
                eq(true), eq((short) 45), eq(Collections.emptyList())))
                .thenReturn(expectedTutor);

        final Tutor result = tutorService.createTutor(
                "Martín Aguirre", "martin.aguirre@mail.com",
                "Italiano desde cero", "Clases pacientes y estructuradas.",
                (short) 45, Collections.emptyList());

        assertEquals(expectedTutor, result); // Tutor.equals compara por id
    }
}
```

- [ ] **Step 2: Correr el test y confirmar que falla**

Run: `mvn -pl services -am test -Dtest=TutorServiceImplTest`
Expected: `COMPILATION ERROR` — `TutorServiceImpl` no tiene ese constructor ni ese `createTutor`.

- [ ] **Step 3: Reescribir la interfaz `TutorService`**

`published` deja de ser parámetro: publicar al crear es una decisión del service (política de negocio, no algo que decida quien llama), así que pasa a ser una constante interna del `TutorServiceImpl`.

```java
package ar.edu.itba.paw.services;

import java.util.List;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;

public interface TutorService {

    List<Tutor> findAll();

    Tutor createTutor(
        String name,
        String email,
        String headline,
        String presentation,
        short minutesPerClass,
        List<TutorLanguage> languages
    );
}
```

- [ ] **Step 4: Reescribir `TutorServiceImpl`**

```java
package ar.edu.itba.paw.services;

import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.TutorDao;

@Service
public class TutorServiceImpl implements TutorService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TutorServiceImpl.class);

    /** Un perfil nuevo se publica de una: no hay borrador editable en este MVP. */
    private static final boolean PUBLISHED_ON_CREATE = true;

    private final TutorDao tutorDao;
    private final UserService userService;
    private final NotificationService notificationService;

    @Autowired
    public TutorServiceImpl(
            final TutorDao tutorDao, final UserService userService, final NotificationService notificationService
    ) {
        this.tutorDao = tutorDao;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Tutor> findAll() {
        return Collections.emptyList();
    }

    @Override
    @Transactional
    public Tutor createTutor(
            final String name, final String email, final String headline, final String presentation,
            final short minutesPerClass, final List<TutorLanguage> languages
    ) {
        final User user = userService.createUser(email, name);
        final Tutor tutor = tutorDao.createTutor(
                user.getUserId(), headline, presentation, PUBLISHED_ON_CREATE, minutesPerClass, languages);
        LOGGER.info("Nuevo perfil de tutor publicado: tutorId={}", user.getUserId());
        return tutor;
    }
}
```

`NotificationService` todavía no existe — este task lo referencia como parámetro del constructor para no tener que volver a tocar la firma en el Task 10, pero **su cuerpo no se llama todavía**. El proyecto no compila hasta terminar este task con un stub mínimo:

```java
package ar.edu.itba.paw.services;

public interface NotificationService {
}
```

(este archivo se reemplaza por el real en el Task 9 — dejarlo vacío acá es intencional, es la interfaz mínima para que `TutorServiceImpl` compile).

- [ ] **Step 5: Correr el test y confirmar que pasa**

Run: `mvn -pl services -am test -Dtest=TutorServiceImplTest`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add service-contracts/src/main/java/ar/edu/itba/paw/services/TutorService.java \
        service-contracts/src/main/java/ar/edu/itba/paw/services/NotificationService.java \
        services/src/main/java/ar/edu/itba/paw/services/TutorServiceImpl.java \
        services/src/test/java/ar/edu/itba/paw/services/TutorServiceImplTest.java
git commit -m "feat: TutorService orquesta UserService + TutorDao"
```

---

## Task 7: Alta de tutor real desde el formulario (cierra la Parte A — persistencia)

**Files:**
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/form/TutorRegisterForm.java`
- Modify: `webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorController.java`
- Modify: `webapp/src/main/webapp/WEB-INF/views/tutor-register.jsp`

**Interfaces:**
- Consumes: `TutorService.createTutor(String, String, String, String, short, List<TutorLanguage>) → Tutor` (Task 6).

No hay test automatizado de esta capa: `webapp` no tiene infraestructura de tests hoy (ni JUnit/Mockito declarados en su `pom.xml`, ni un controller test existente que seguir de referencia) — armar esa infraestructura desde cero es un task aparte, no de este plan. La verificación de este task es manual (Step 4).

- [ ] **Step 1: Agregar los campos que faltan al form**

```java
package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class TutorRegisterForm {

    @NotBlank(message = "Ingresá tu nombre")
    @Size(min = 2, max = 120, message = "Tiene que tener entre 2 y 120 caracteres")
    private String name;

    @NotBlank(message = "Ingresá tu email")
    @Email(message = "El email no es válido")
    private String email;

    @NotBlank(message = "Ingresa tu subtitulo")
    @Size(min = 2, max = 60, message = "Tiene que tener entre 2 y 60 caracteres")
    private String headline;

    @NotBlank(message = "Ingresá tu presentacion")
    @Size(min = 2, max = 60, message = "Tiene que tener entre 2 y 60 caracteres")
    private String presentation;

    @NotNull(message = "Indicá cuánto dura tu clase")
    @Min(value = 15, message = "La clase tiene que durar al menos 15 minutos")
    @Max(value = 180, message = "La clase no puede durar más de 180 minutos")
    private Short minutesPerClass;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public String getPresentation() { return presentation; }
    public void setPresentation(String presentation) { this.presentation = presentation; }

    public Short getMinutesPerClass() { return minutesPerClass; }
    public void setMinutesPerClass(Short minutesPerClass) { this.minutesPerClass = minutesPerClass; }
}
```

- [ ] **Step 2: Actualizar el controller**

```java
package ar.edu.itba.paw.webapp.controller;

import java.util.Collections;
import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.webapp.form.TutorRegisterForm;
import ar.edu.itba.paw.services.TutorService;

@Controller
public class TutorController {

    private final TutorService ts;

    @Autowired
    public TutorController(final TutorService ts) {
        this.ts = ts;
    }

    @RequestMapping("/tutor-register")
    public ModelAndView tutorRegister(@ModelAttribute TutorRegisterForm tutorForm) {
        final ModelAndView mov = new ModelAndView("tutor-register");
        mov.addObject("tutorRegisterForm", tutorForm);
        return mov;
    }

    @RequestMapping(value = "/tutor-register", method = RequestMethod.POST)
    public ModelAndView createUser(
            @Valid @ModelAttribute TutorRegisterForm tutorForm, final BindingResult errors
    ) {
        final ModelAndView mv = new ModelAndView("tutor-register");
        mv.addObject("tutorRegisterForm", tutorForm);

        if (errors.hasErrors()) {
            return mv;
        }

        ts.createTutor(
            tutorForm.getName(),
            tutorForm.getEmail(),
            tutorForm.getHeadline(),
            tutorForm.getPresentation(),
            tutorForm.getMinutesPerClass(),
            Collections.emptyList()
        );

        return new ModelAndView("redirect:/");
    }
}
```

(saca el `import java.time.LocalDateTime;` que no se usaba, y los `true`/`(short)120` hardcodeados que cruzaban de controller a service).

- [ ] **Step 3: Agregar los campos nuevos al JSP**

En `tutor-register.jsp`, dentro del `<form:form>`, antes de `headline`:

```jsp
            <ui:input path="name" label="Nombre y apellido" required="true"
                      hint="Así te van a ver los alumnos" />

            <ui:input path="email" label="Email de contacto" type="email" required="true"
                      hint="Acá te llega la confirmación cuando publiques tu perfil" />

            <ui:input path="headline" label="Subtítulo" required="true"
                      hint="Ej: Profesor de alemán con 5 años de experiencia" />

            <ui:input path="presentation" label="Presentación" type="textarea" rows="5" required="true"
                      hint="Contale a los alumnos sobre vos..." />

            <ui:input path="minutesPerClass" label="Duración de la clase (minutos)" type="number" required="true"
                      hint="Ej: 50" />
```

- [ ] **Step 4: Verificación manual**

No hay test automatizado para esta capa (ver nota arriba). Verificar a mano:

1. Copiar `webapp/src/main/resources/application.properties.example` (Task 8) a `webapp/src/main/resources/application.properties` y completar `db.*` contra una Postgres local vacía.
2. Run: `mvn -f webapp/pom.xml jetty:run`
3. Ir a `http://localhost:8000/tutor-register`, completar el form y enviar.
4. Confirmar redirect a `/` sin error 500.
5. `psql` contra la base: `SELECT * FROM users; SELECT * FROM tutor_profiles;` — debe aparecer la fila nueva en ambas.

- [ ] **Step 5: Commit**

```bash
git add webapp/src/main/java/ar/edu/itba/paw/webapp/form/TutorRegisterForm.java \
        webapp/src/main/java/ar/edu/itba/paw/webapp/controller/TutorController.java \
        webapp/src/main/webapp/WEB-INF/views/tutor-register.jsp
git commit -m "feat: alta de tutor persiste de verdad (users + tutor_profiles)"
```

---

## Task 8: Infraestructura de mailing (dependencias + config)

Arranca la Parte B. `TutorServiceImplTest` (Task 6) y el flujo entero siguen funcionando sin esto — recién en el Task 10 se conecta.

**Files:**
- Modify: `services/pom.xml` (agrega `spring-context-support` y `com.sun.mail:javax.mail` — versiones ya están en el `dependencyManagement` del pom padre)
- Create: `webapp/src/main/resources/application.properties.example`
- Create: `services/src/main/java/ar/edu/itba/paw/services/config/MailConfig.java`
- Create: `services/src/main/resources/mail/messages.properties`
- Create: `services/src/main/resources/mail/messages_en.properties`

**Interfaces:**
- Produces: bean `JavaMailSender` y bean `MessageSource` (nombre `mailMessageSource`) y bean `ThreadPoolTaskExecutor`. Los consume `NotificationServiceImpl` en el Task 9.

- [ ] **Step 1: Agregar dependencias a `services/pom.xml`**

```xml
<dependency>
  <groupId>org.springframework</groupId>
  <artifactId>spring-context-support</artifactId>
</dependency>
<dependency>
  <groupId>com.sun.mail</groupId>
  <artifactId>javax.mail</artifactId>
</dependency>
```

- [ ] **Step 2: Documentar las properties nuevas**

Crear `webapp/src/main/resources/application.properties.example` (este archivo SÍ se commitea — no matchea los patrones de `.gitignore`, que solo excluyen `application.properties` y `application-*.properties`):

```properties
# Copiar a application.properties (gitignoreado) y completar con valores reales.
# Nunca commitear application.properties.

db.url=jdbc:postgresql://localhost:5432/paw2026b02
db.username=paw2026b02
db.password=paw2026b02

# SMTP para el mail de bienvenida al tutor. Con Gmail: mail.username es la cuenta
# completa y mail.password es una "contraseña de aplicación" (no la del login).
mail.host=smtp.gmail.com
mail.port=587
mail.username=
mail.password=
mail.from=no-reply@parla.example
```

- [ ] **Step 3: Escribir los bundles de mail (es + en)**

`services/src/main/resources/mail/messages.properties`:

```properties
tutor.welcome.subject=Tu perfil de tutor en Parla ya está publicado
tutor.welcome.body=Hola {0},\n\nTu perfil "{1}" ya está publicado en Parla: los alumnos ya pueden encontrarte y reservar clases con vos.\n\nSaludos,\nEl equipo de Parla
```

`services/src/main/resources/mail/messages_en.properties`:

```properties
tutor.welcome.subject=Your tutor profile on Parla is live
tutor.welcome.body=Hi {0},\n\nYour profile "{1}" is now published on Parla: students can already find you and book classes with you.\n\nBest,\nThe Parla team
```

(`.properties` va en Latin-1/`\uXXXX` por convención de Java — `é`=é, `ó`... acá el único caso es "está" → `é`).

- [ ] **Step 4: `MailConfig`**

```java
package ar.edu.itba.paw.services.config;

import java.util.Properties;
import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class MailConfig {

    @Value("${mail.host}")
    private String mailHost;

    @Value("${mail.port}")
    private int mailPort;

    @Value("${mail.username}")
    private String mailUsername;

    @Value("${mail.password}")
    private String mailPassword;

    @Bean
    public JavaMailSender javaMailSender() {
        final JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(mailHost);
        sender.setPort(mailPort);
        sender.setUsername(mailUsername);
        sender.setPassword(mailPassword);

        final Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        return sender;
    }

    @Bean(name = "mailMessageSource")
    public MessageSource mailMessageSource() {
        final ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("mail/messages");
        source.setDefaultEncoding("UTF-8");
        return source;
    }

    @Bean
    public ThreadPoolTaskExecutor taskExecutor() {
        final ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("mail-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
```

`MailConfig` vive en `ar.edu.itba.paw.services.config`, subpaquete de `ar.edu.itba.paw.services` — ya cubierto por el `@ComponentScan` de `WebConfig`, no hace falta tocar nada ahí.

- [ ] **Step 5: Verificar que compila**

Run: `mvn -pl services -am compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add services/pom.xml \
        webapp/src/main/resources/application.properties.example \
        services/src/main/java/ar/edu/itba/paw/services/config/MailConfig.java \
        services/src/main/resources/mail/messages.properties \
        services/src/main/resources/mail/messages_en.properties
git commit -m "feat: infraestructura de mailing (JavaMailSender, bundles, executor async)"
```

---

## Task 9: `NotificationService`

**Files:**
- Modify: `service-contracts/src/main/java/ar/edu/itba/paw/services/NotificationService.java` (reemplaza el stub vacío del Task 6)
- Create: `services/src/main/java/ar/edu/itba/paw/services/NotificationServiceImpl.java`
- Test: `services/src/test/java/ar/edu/itba/paw/services/NotificationServiceImplTest.java`

**Interfaces:**
- Consumes: bean `JavaMailSender`, bean `mailMessageSource` (Task 8).
- Produces: `NotificationService.notifyTutorProfilePublished(long tutorId, String email, String name, String headline, Locale locale)`. Lo consume `TutorServiceImpl` en el Task 10.

El locale es un **parámetro**, nunca `LocaleContextHolder`: este método corre en el thread del executor async (Task 8), no en el del request — `LocaleContextHolder` ahí adentro devolvería el locale de quien disparó la acción, no el del destinatario del mail (regla de AGENTS.md).

- [ ] **Step 1: Escribir el test (falla: `NotificationServiceImpl` no existe)**

El test usa un mail sender "fake" que hereda de `JavaMailSenderImpl` y guarda lo que le mandaron a enviar, en vez de mandarlo de verdad — así se assertea **estado** (qué se armó para enviar), no una interacción con un mock (`Mockito.verify()` está prohibido para tests de service, y acá además ni hace falta Mockito).

```java
package ar.edu.itba.paw.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceImplTest {

    /** Registra los mails que le piden enviar en vez de mandarlos de verdad. */
    static class RecordingMailSender extends JavaMailSenderImpl {
        private final List<SimpleMailMessage> sent = new ArrayList<>();

        @Override
        public void send(final SimpleMailMessage simpleMessage) {
            sent.add(simpleMessage);
        }

        List<SimpleMailMessage> getSent() { return sent; }
    }

    private ResourceBundleMessageSource mailMessageSource() {
        final ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("mail/messages");
        source.setDefaultEncoding("UTF-8");
        return source;
    }

    @Test
    void notifyTutorProfilePublishedSendsMailInRecipientLocale() {
        final RecordingMailSender mailSender = new RecordingMailSender();
        final NotificationServiceImpl service =
                new NotificationServiceImpl(mailSender, mailMessageSource(), "no-reply@parla.test");

        service.notifyTutorProfilePublished(
                1L, "camila.rossi@mail.com", "Camila Rossi", "Business English", Locale.forLanguageTag("en"));

        assertEquals(1, mailSender.getSent().size());
        final SimpleMailMessage sent = mailSender.getSent().get(0);
        assertEquals("no-reply@parla.test", sent.getFrom());
        assertEquals("camila.rossi@mail.com", sent.getTo()[0]);
        assertEquals("Your tutor profile on Parla is live", sent.getSubject());
        assertTrue(sent.getText().contains("Camila Rossi"));
        assertTrue(sent.getText().contains("Business English"));
    }

    @Test
    void notifyTutorProfilePublishedUsesSpanishByDefault() {
        final RecordingMailSender mailSender = new RecordingMailSender();
        final NotificationServiceImpl service =
                new NotificationServiceImpl(mailSender, mailMessageSource(), "no-reply@parla.test");

        service.notifyTutorProfilePublished(
                2L, "diego.ferran@mail.com", "Diego Ferrán", "Conversación", Locale.forLanguageTag("es"));

        final SimpleMailMessage sent = mailSender.getSent().get(0);
        assertEquals("Tu perfil de tutor en Parla ya está publicado", sent.getSubject());
    }
}
```

- [ ] **Step 2: Correr el test y confirmar que falla**

Run: `mvn -pl services -am test -Dtest=NotificationServiceImplTest`
Expected: `COMPILATION ERROR` — no existe `NotificationServiceImpl` con ese constructor/método.

- [ ] **Step 3: Reemplazar el stub de `NotificationService`**

```java
package ar.edu.itba.paw.services;

import java.util.Locale;

public interface NotificationService {

    /** Dispara async (ver MailConfig): el llamador no espera a que el mail salga. */
    void notifyTutorProfilePublished(long tutorId, String email, String name, String headline, Locale locale);
}
```

- [ ] **Step 4: Implementar `NotificationServiceImpl`**

```java
package ar.edu.itba.paw.services;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final JavaMailSender mailSender;
    private final MessageSource mailMessageSource;
    private final String mailFrom;

    @Autowired
    public NotificationServiceImpl(
            final JavaMailSender mailSender,
            @Qualifier("mailMessageSource") final MessageSource mailMessageSource,
            @Value("${mail.from}") final String mailFrom
    ) {
        this.mailSender = mailSender;
        this.mailMessageSource = mailMessageSource;
        this.mailFrom = mailFrom;
    }

    @Override
    @Async
    public void notifyTutorProfilePublished(
            final long tutorId, final String email, final String name, final String headline, final Locale locale
    ) {
        final String subject = mailMessageSource.getMessage("tutor.welcome.subject", null, locale);
        final String body = mailMessageSource.getMessage("tutor.welcome.body", new Object[]{name, headline}, locale);

        final SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);

        LOGGER.info("Mail de bienvenida enviado a tutor {} ({})", tutorId, email);
    }
}
```

- [ ] **Step 5: Correr el test y confirmar que pasa**

Run: `mvn -pl services -am test -Dtest=NotificationServiceImplTest`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add service-contracts/src/main/java/ar/edu/itba/paw/services/NotificationService.java \
        services/src/main/java/ar/edu/itba/paw/services/NotificationServiceImpl.java \
        services/src/test/java/ar/edu/itba/paw/services/NotificationServiceImplTest.java
git commit -m "feat: NotificationService manda el mail de bienvenida al tutor"
```

---

## Task 10: Conectar `NotificationService` a `TutorServiceImpl` (cierra la Parte B)

**Files:**
- Modify: `services/src/main/java/ar/edu/itba/paw/services/TutorServiceImpl.java`
- Modify: `services/src/test/java/ar/edu/itba/paw/services/TutorServiceImplTest.java`

**Interfaces:**
- Consumes: `NotificationService.notifyTutorProfilePublished(long, String, String, String, Locale)` (Task 9).

- [ ] **Step 1: Extender el test para cubrir el nuevo comportamiento**

Agregar `Locale` a los imports y, en `createTutorCreatesUserThenTutorProfile`, asegurarse de que sigue pasando (no cambia su aserción: `NotificationService` sigue siendo un mock que no falla si se lo invoca sin stub). Agregar un segundo test que sí mira ese comportamiento:

```java
    @Test
    void createTutorNotifiesTheNewTutorInTheirOwnLocale() {
        final TutorServiceImpl tutorService = new TutorServiceImpl(tutorDao, userService, notificationService);

        final User user = new User(9L, "lucia.benitez@mail.com", null, "Lucía Benítez", null, "en", OffsetDateTime.now());
        when(userService.createUser("lucia.benitez@mail.com", "Lucía Benítez")).thenReturn(user);
        when(tutorDao.createTutor(eq(9L), eq("Conversación en francés"), eq("Clases dinámicas."),
                eq(true), eq((short) 60), eq(Collections.emptyList())))
                .thenReturn(new Tutor(9L, "Conversación en francés", "Clases dinámicas.",
                        true, (short) 60, null, LocalDateTime.now(), Collections.emptyList()));

        tutorService.createTutor("Lucía Benítez", "lucia.benitez@mail.com",
                "Conversación en francés", "Clases dinámicas.", (short) 60, Collections.emptyList());

        verify(notificationService).notifyTutorProfilePublished(
                9L, "lucia.benitez@mail.com", "Lucía Benítez", "Conversación en francés", Locale.forLanguageTag("en"));
    }
```

Agregar los imports que faltan: `import java.util.Locale;` y `import static org.mockito.Mockito.verify;`.

> Nota sobre la regla "prohibido `Mockito.verify()`": esa regla apunta a no testear *implementación* de la lógica de negocio (cuántas veces se llamó un helper interno, en qué orden). Acá `notifyTutorProfilePublished(...)` es un **efecto de borde deliberado y expuesto** del método (mandar el mail es parte del contrato de "publicar un perfil", tal como lo dice AGENTS.md: "ningún flujo puede olvidarse de notificar") — no hay otro valor de retorno ni estado mutable que lo exponga, así que `verify()` es la única forma de comprobar que ese efecto ocurrió. Es la excepción, no la regla: para todo lo demás en este archivo (`createTutorCreatesUserThenTutorProfile`) seguimos asertando el valor devuelto.

- [ ] **Step 2: Correr el test y confirmar que el nuevo falla**

Run: `mvn -pl services -am test -Dtest=TutorServiceImplTest`
Expected: `createTutorNotifiesTheNewTutorInTheirOwnLocale` FALLA (`Wanted but not invoked`) — `TutorServiceImpl.createTutor` todavía no llama a `notificationService`.

- [ ] **Step 3: Llamar a `notificationService` desde `createTutor`**

En `TutorServiceImpl.java`, agregar el import `java.util.Locale` y, después de loguear la creación:

```java
    @Override
    @Transactional
    public Tutor createTutor(
            final String name, final String email, final String headline, final String presentation,
            final short minutesPerClass, final List<TutorLanguage> languages
    ) {
        final User user = userService.createUser(email, name);
        final Tutor tutor = tutorDao.createTutor(
                user.getUserId(), headline, presentation, PUBLISHED_ON_CREATE, minutesPerClass, languages);
        LOGGER.info("Nuevo perfil de tutor publicado: tutorId={}", user.getUserId());
        notificationService.notifyTutorProfilePublished(
                user.getUserId(), email, name, headline, Locale.forLanguageTag(user.getLocale()));
        return tutor;
    }
```

- [ ] **Step 4: Correr todos los tests del módulo y confirmar que pasan**

Run: `mvn -pl services -am test`
Expected: `BUILD SUCCESS`, todos los tests de `UserServiceImplTest`, `TutorServiceImplTest` y `NotificationServiceImplTest` en verde.

- [ ] **Step 5: Verificación manual end-to-end (opcional, requiere SMTP real)**

Completar `mail.username`/`mail.password` en `application.properties` con una cuenta de Gmail + contraseña de aplicación, repetir el Step 4 del Task 7 (`jetty:run` + completar el form), y confirmar que llega el mail de bienvenida a la casilla usada en el form.

- [ ] **Step 6: Commit**

```bash
git add services/src/main/java/ar/edu/itba/paw/services/TutorServiceImpl.java \
        services/src/test/java/ar/edu/itba/paw/services/TutorServiceImplTest.java
git commit -m "feat: notificar al tutor por mail al publicar su perfil"
```

---

## Resultado al terminar

- Alta de tutor (`POST /tutor-register`) persiste de verdad en Postgres: `users` + `tutor_profiles` + `tutor_languages`.
- `DataSource`/transacciones/schema-init viven en `persistence`, no en `webapp` — `webapp` ya no depende de `spring-jdbc` ni `postgresql`.
- Al publicar un perfil, el tutor recibe un mail de bienvenida en su propio locale (`es`/`en`), mandado async con un executor que drena al shutdown.
- 6 clases de test nuevas (`UserDaoJdbcTest`, `TutorDaoJdbcTest`, `UserServiceImplTest`, `TutorServiceImplTest`, `NotificationServiceImplTest` + la extensión del Task 10), todas corribles sin Postgres real (HSQLDB para persistencia, mocks/fakes para services).

**No queda cubierto** (recordatorio del recorte de alcance): listado de tutores contra la base, reservas de clase, Spring Security, i18n de las vistas.
