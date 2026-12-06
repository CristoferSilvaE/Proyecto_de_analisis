# Canvia ATS — Gestión de Reclutamiento y Selección de Talento TI

Plataforma web para gestionar vacantes, postulaciones, evaluación ATS de currículums, candidatos, entrevistas técnicas y notificaciones por portal y correo electrónico.

## 1. Tecnologías

- Java 21
- Spring Boot 4.1.2
- Maven (Maven Wrapper incluido)
- Spring MVC y Thymeleaf
- Spring Security
- Spring Data JPA / Hibernate
- MySQL
- Spring Boot Mail (SMTP Gmail)
- Apache PDFBox para lectura de currículums PDF
- Bootstrap 5.3.2 y Bootstrap Icons

## 2. Requisitos previos

Instala y verifica:

1. JDK 21.
2. MySQL Server y MySQL Workbench (o un cliente equivalente).
3. Visual Studio Code.
4. Extensiones de VS Code: Extension Pack for Java y Spring Boot Extension Pack.

Comprueba Java desde una terminal:

```powershell
java -version
```

Debe mostrar Java 21.

## 3. Descargar el proyecto

Clona el repositorio:

```bash
git git clone https://github.com/CristoferSilvaE/Proyecto_de_analisis.git
cd Proyecto_de_analisis
```

Abre la carpeta en VS Code:

```bash
code .
```

Si vas a trabajar con una rama específica, cámbiate a ella después de clonar:

```bash
git switch nombre-de-la-rama
git pull
```

## 4. Preparar MySQL (creación automática)

La aplicación utiliza la base de datos **gestion_talento_ti**. En el perfil de desarrollo, el proyecto puede crear la base de datos y las tablas automáticamente.

1. Instala e inicia MySQL Server.
2. Asegúrate de tener un usuario MySQL con permisos para crear bases de datos y tablas (por ejemplo, un usuario local de desarrollo).
3. No necesitas crear manualmente las tablas ni importar un dump para una instalación nueva.
4. El archivo `application-dev.yml` habilita:
   - `createDatabaseIfNotExist=true` en la URL JDBC: Connector/J solicita crear `gestion_talento_ti` si todavía no existe.
   - `spring.jpa.hibernate.ddl-auto=update`: Hibernate genera las tablas que falten a partir de las entidades JPA y aplica actualizaciones de esquema compatibles.

También se incluye un script opcional en `database/01_create_database.sql` por si prefieres crear la base desde MySQL Workbench. No crea las tablas; esas las genera Hibernate al iniciar la aplicación.

### ¿Qué datos se inicializan?

En el perfil `dev`, `DemoDataInitializer` crea de forma idempotente las cuentas de demostración que falten, perfiles básicos, vacantes, criterios y postulaciones de prueba. También garantiza el estado inicial `RECIBIDA`, necesario para registrar las postulaciones.

En una base nueva se preparan tres candidatos de demostración (Juan, Ana y Luis), un reclutador de demostración, hasta cinco vacantes y hasta diez postulaciones para pruebas. Si ya existen registros, el inicializador comprueba duplicados antes de insertar; no borra las cuentas ni las postulaciones existentes.

**Importante sobre `update`:** es una opción práctica para desarrollo, no un sistema completo de migraciones. No elimina automáticamente tablas o columnas sobrantes y no garantiza transformar de forma segura cualquier cambio complejo de tipos o restricciones. Haz respaldos antes de probar cambios de esquema sobre una base con información importante. No uses `create` ni `create-drop` porque pueden eliminar datos.

Para producción no debe utilizarse esta configuración de desarrollo: se debe gestionar el esquema con migraciones SQL versionadas y arrancar Hibernate con `ddl-auto: validate`.

## 5. Crear la configuración local application-dev.yml

El archivo con credenciales locales no se versiona en Git. Debes crearlo en tu equipo a partir del ejemplo.

En VS Code, desde la raíz del proyecto, abre la terminal PowerShell y ejecuta:

```powershell
Copy-Item src/main/resources/application-dev.example.yml src/main/resources/application-dev.yml
```

En el Explorador de VS Code abre:

`src/main/resources/application-dev.yml`

Modifica estos valores:

### 5.1 Conexión MySQL

Dentro de `spring.datasource`:

- `url`: deja `jdbc:mysql://localhost:3306/gestion_talento_ti...` si MySQL está instalado localmente.
- `username`: usuario de MySQL, por ejemplo `root`.
- `password`: contraseña de ese usuario de MySQL.

Ejemplo:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/gestion_talento_ti?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=America/Lima&allowPublicKeyRetrieval=true
    username: root
    password: "TU_PASSWORD_MYSQL"
```

### 5.2 Correo SMTP de Gmail

En el mismo archivo, busca `spring.mail` y modifica:

- `username`: cuenta Gmail que enviará las notificaciones de Canvia ATS.
- `password`: contraseña de aplicación de Google de esa cuenta (no es la contraseña normal de Gmail).

Ejemplo:

```yaml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: "canvia.remitente@gmail.com"
    password: "abcdefghijklmnop"
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true
```

Reemplaza los valores de ejemplo por tus propios datos. La contraseña de aplicación suele mostrarse en grupos separados; introdúcela sin espacios. Mantén las comillas.

## 6. Obtener una contraseña de aplicación de Google

Se recomienda crear una cuenta Gmail exclusiva para el remitente del sistema, en lugar de utilizar una cuenta personal.

1. Inicia sesión en la cuenta Gmail que enviará los correos.
2. Abre [Seguridad de la cuenta de Google](https://myaccount.google.com/security).
3. Activa la **Verificación en dos pasos**.
4. Después, abre [Contraseñas de aplicaciones](https://myaccount.google.com/apppasswords).
5. Si Google lo permite, crea una contraseña de aplicación. Puedes identificarla como `Canvia ATS`.
6. Copia la contraseña generada (normalmente 16 caracteres).
7. Pégala en `spring.mail.password` dentro de tu archivo local `application-dev.yml`.

Si no aparece la opción de contraseñas de aplicaciones, revisa las condiciones de seguridad de la cuenta. Algunas cuentas administradas por una organización, con protección avanzada o determinadas políticas no permiten esta función.

**Importante:** no utilices tu contraseña habitual de Gmail. No compartas la contraseña de aplicación ni la subas al repositorio.

## 7. Ejecutar desde Visual Studio Code

El archivo `src/main/resources/application.yml` activa el perfil `dev`, por lo que Spring Boot cargará `application-dev.yml`. Al iniciar por primera vez, espera a que Hibernate cree las tablas y a que el inicializador prepare los datos de demostración.

Puedes ejecutar el proyecto de cualquiera de estas formas:

### Opción A: Spring Boot Dashboard

1. Abre la vista **Spring Boot Dashboard** en VS Code.
2. Localiza `ats-gestion-talento`.
3. Presiona el botón ▶ para iniciar la aplicación.

### Opción B: Terminal

En Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

En macOS o Linux:

```bash
./mvnw spring-boot:run
```

Cuando Spring Boot indique que el servidor inició correctamente, abre:

[http://localhost:8080](http://localhost:8080)

Para detenerlo desde la terminal, utiliza `Ctrl + C`.

## 8. Probar el envío de correos

Los correos se envían desde la cuenta Gmail configurada en `spring.mail.username` hacia la dirección registrada en el perfil del candidato.

- El remitente es la cuenta Gmail SMTP configurada.
- El destinatario es el correo del candidato guardado en la base de datos.
- Las notificaciones del portal se registran independientemente del envío SMTP.

Para una prueba real, utiliza una cuenta destinataria propia o una dirección cuyo titular haya autorizado la recepción. Un formato de correo válido no demuestra que la dirección exista ni que pertenezca al candidato. Antes de usar el sistema con usuarios reales, debe verificarse la propiedad del correo mediante un código o enlace de confirmación.

## 9. Seguridad y archivos locales

- `application-dev.yml` está incluido en `.gitignore` y no debe subirse a GitHub.
- No pegues contraseñas reales en `application-dev.example.yml`, `application.yml`, el README ni en capturas.
- El archivo `application-dev.example.yml` contiene únicamente valores de ejemplo.
- No compartas respaldos de base de datos que contengan datos personales o currículums sin autorización.
- Utiliza cuentas de prueba controladas para las demostraciones.

Antes de realizar un commit, comprueba:

```bash
git status
```

Asegúrate de que `src/main/resources/application-dev.yml` no aparezca entre los archivos preparados para commit.

## 10. Problemas frecuentes

| Problema | Qué revisar |
|---|---|
| Error de conexión a MySQL | Servicio MySQL activo, puerto, nombre de base de datos, usuario y contraseña. |
| Error al crear la base de datos | Verifica que MySQL esté activo y que el usuario tenga permiso `CREATE`; también puedes ejecutar `database/01_create_database.sql` desde Workbench. |
| Hibernate informa que falta una tabla | Confirma que el perfil `dev` esté activo y que `ddl-auto: update` esté configurado en `application-dev.yml`; revisa los logs de Hibernate. |
| Error SMTP `Authentication failed` | Cuenta remitente, verificación en dos pasos y contraseña de aplicación. |
| El correo no llega al destinatario | Revisar la dirección registrada, spam y posibles avisos de entrega fallida. |
| Spring Boot no encuentra la configuración | Confirmar que el archivo se llame exactamente `application-dev.yml` y esté en `src/main/resources`. |
| Puerto 8080 ocupado | Detener la otra instancia de la aplicación o liberar el puerto. |

---

**Canvia ATS — Proyecto de Gestión de Reclutamiento y Selección de Talento TI.**

## 11. Despliegue en producción (Neon + Render)

La rama `deploy/render` ejecuta la aplicación con el perfil `prod` (`application-prod.yml`) sobre PostgreSQL en [Neon](https://neon.tech) y la publica en [Render](https://render.com) con Docker.

1. **Neon**: crea un proyecto y una base `gestion_talento_ti`. Copia el host, usuario y contraseña de la cadena de conexión.
2. **Render**: *New → Blueprint*, elige este repositorio (usa `render.yaml`) y completa las variables:

| Variable | Valor |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://<host-neon>/gestion_talento_ti?sslmode=require` |
| `DB_USERNAME` / `DB_PASSWORD` | Usuario y contraseña de Neon |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | Cuenta Gmail y contraseña de aplicación (opcional) |

Hibernate crea las tablas al arrancar (`ddl-auto: update`) y se cargan los usuarios y vacantes demo.

Notas del plan gratuito de Render: el servicio se suspende tras 15 minutos sin tráfico (el primer acceso tarda ~1 minuto) y el disco es efímero, por lo que los CV subidos a `uploads/cvs` se pierden en cada redeploy. Los datos de la base en Neon sí persisten.

Prueba local de la imagen:

```bash
docker build -t canvia-ats .
docker run -p 8080:8080 -e DATABASE_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... canvia-ats
```
