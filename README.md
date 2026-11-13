# Parla

Aplicación web de reserva de clases con tutores de idiomas. Spring MVC + JSP + Hibernate sobre PostgreSQL. 
Se encuentra en producción en la URL http://pawserver.it.itba.edu.ar/paw-2026b-02/.

## Usuarios para probar la aplicación

Ambas credenciales son válidas tanto para Parla como para Proton.

### Tutor

Email: tutor_parla@proton.me
Contraseña: Tutorparla02$

### Usuario

Email: user_parla@proton.me
Contraseña: Userparlag02$

### Administrador

Email: admin_parla@proton.me
Contraseña: Adminparla02$

El panel de administración se abre con el botón **Admin** de la barra de navegación (`/admin`). Tiene
tres solapas:

- **Denuncias**: descartar denuncias o borrar la reseña denunciada.
- **Certificados**: ver, verificar o rechazar certificados pendientes; al rechazar se avisa al tutor por
  mail.
- **Administradores**: agregar un administrador por email y ver la lista.

## Entorno local

### Requerimientos

- Java 21
- Maven 3.9+
- Una base de datos PostgreSQL

### Instalación

1. Clonar el repositorio:

```bash
git clone https://bitbucket.org/itba/paw-2026b-02
cd paw-2026b-02
```

2. Crear una base de datos PostgreSQL

3. Crear el archivo `webapp/src/main/resources/application.properties`, completando los datos que sean necesarios:

```properties
db.url=jdbc:postgresql://[url de la base de datos]
db.username=[nombre de usuario]
db.password=[contraseña]

app.base-url=https://pawserver.it.itba.edu.ar/paw-2026b-02

mail.host=smtp.gmail.com
mail.port=587
mail.address=parlaadmin@gmail.com
mail.password=jbsmibmerqkbovro
```

4. Crear el archivo `webapp/src/main/resources/rememberme.key` con una clave secreta aleatoria. La aplicación la usa para firmar las cookies de "Recordarme" y no arranca si el archivo no existe. Está en el `.gitignore`: no se versiona, y cada entorno debe tener su propia clave.

```bash
openssl rand -base64 48 > webapp/src/main/resources/rememberme.key
```

Sirve cualquier texto largo e impredecible; si no se dispone de `openssl`, se puede escribir uno a mano en ese archivo.

5. Dentro del directorio de proyecto, se debe compilar la aplicación con el siguiente comando:

```bash
mvn clean install
```

6. Iniciar la applicacion:

```bash
mvn jetty:run -pl webapp
```

7. Abrir `http://localhost:8000` en el navegador.