# Parla

Aplicación web de reserva de clases con tutores de idiomas. Spring MVC + JSP + JDBC sobre PostgreSQL,
Maven multi-módulo (`model`, `persistence-contracts`, `persistence`, `service-contracts`, `services`,
`webapp`).

## Requisitos

- Java 21
- Maven
- PostgreSQL (probado con la versión 18)

## Configuración del entorno local

### 1. Base de datos

Creá un rol y una base dedicados para la app (no uses el superusuario `postgres` directamente):

```bash
psql -U postgres -h localhost -c "CREATE ROLE paw_app WITH LOGIN PASSWORD 'paw_app_dev';"
psql -U postgres -h localhost -c "CREATE DATABASE paw OWNER paw_app;"
```

Las tablas se crean solas: al arrancar, `PersistenceConfig` corre
`persistence/src/main/resources/sql/schema.sql` contra la base configurada (`DataSourceInitializer`),
así que alcanza con que la base exista vacía.

Si tu base ya existía de antes, `CREATE TABLE IF NOT EXISTS` no la actualiza: corré una sola vez la
migración, que es idempotente y no borra datos.

```bash
psql -U paw_app -h localhost -d paw -f persistence/src/main/resources/sql/migration-001-tutor-modality-and-levels.sql
```

Si tu base ya tenía tutores publicados de antes de H7.1 (columna `users.profile_image_id`), corré también esta
migración una sola vez: copia la foto de perfil que cada tutor ya tenía en `tutor_profiles.profile_image_id`
hacia la columna compartida de `users`, sin tocar ni borrar la de `tutor_profiles`. Es idempotente.

```bash
psql -U paw_app -h localhost -d paw -f persistence/src/main/resources/sql/migration-004-users-profile-image.sql
```

Si tu base tiene usuarios o tutores creados antes de la tabla `user_roles`, corré también esta migración una
sola vez: les asigna `ROLE_STUDENT` a todos los usuarios y `ROLE_TUTOR` a quienes ya tienen perfil de tutor.
Sin ella, esos tutores ven "Conviértete en tutor" en la navbar. Es idempotente; los afectados tienen que
volver a iniciar sesión.

```bash
psql -U paw_app -h localhost -d paw -f persistence/src/main/resources/sql/migration-006-backfill-user-roles.sql
```

### 2. `application.properties`

La app necesita `webapp/src/main/resources/application.properties` con las credenciales de conexión.
Este archivo **no se versiona** (está en `.gitignore`, junto con `application-*.properties`) porque
contiene credenciales — cada quien crea el suyo localmente:

```properties
db.url=jdbc:postgresql://localhost:5432/paw
db.username=paw_app
db.password=paw_app_dev

# Base URL publica de la app: con esto se arman los links de los mails.
app.base-url=http://localhost:8000

# Cuenta de envio (en Gmail, una app password, no la clave de la cuenta).
mail.host=smtp.gmail.com
mail.port=587
mail.address=cuenta@gmail.com
mail.from=Parla <cuenta@gmail.com>
mail.password=app-password
```

Todas las claves son obligatorias (salvo `mail.from`, que por defecto toma `mail.address`): si falta
una, Spring no resuelve el placeholder y el contexto no arranca.

Si este archivo no existe, o los datos son incorrectos, el contexto de Spring falla al arrancar y
Jetty responde **503 Service Unavailable** en todas las rutas.

### 3. `rememberme.key`

Spring Security firma las cookies de *remember-me* con una key que se lee de
`webapp/src/main/resources/rememberme.key`. Tampoco se versiona (está en `.gitignore`): una key pública
permitiría forjar tokens. Cada quien genera la suya localmente:

```bash
openssl rand -base64 48 > webapp/src/main/resources/rememberme.key
```

Sin este archivo el contexto de Spring no arranca. Los tests usan una key dummy versionada en
`webapp/src/test/resources/rememberme.key`, que pisa a la real sólo en el classpath de test.

### 4. Datos

No hay seed: la base arranca vacía y los tutores se cargan desde la propia app, en
`http://localhost:8000/nuevo-tutor`. Con la base vacía el listado muestra su estado vacío, con el
link para publicar el primer perfil.

## Correr la app

```bash
mvn -pl webapp -am clean package -DskipTests
mvn -pl webapp jetty:run
```

La app queda disponible en `http://localhost:8000/`.

## Estado del proyecto

Todavía no hay Spring Security configurado (sin roles, sin login), por lo que no existen credenciales
de usuario por nivel de acceso para documentar acá. Esta sección se completa cuando se implemente
autenticación/autorización.
