# Canvia ATS — Incorporación de Flyway

Este paquete prepara el proyecto para que Flyway administre el esquema de MySQL y Hibernate valide las entidades con `ddl-auto: validate`.

## Contenido

- `migrations/V1__crear_esquema_base.sql`: crea las 14 tablas, PK, FK, UNIQUE, CHECK, valores predeterminados y catálogo inicial de estados.
- `migrations/V2__normalizar_restricciones_y_defaults.sql`: actualiza los valores predeterminados y CHECK en una base que ya tiene las tablas. No elimina tablas ni registros.
- `aplicar_migraciones_flyway.ps1`: modifica `pom.xml`, las configuraciones YAML que encuentre, `EvaluacionPreseleccion.java` y copia las migraciones. Crea un respaldo de los archivos modificados.

## Aplicación en tu copia local

1. Descarga y extrae este ZIP.
2. Abre PowerShell en la raíz de tu repositorio `Proyecto_de_analisis` (la carpeta que contiene `pom.xml`).
3. Ejecuta el script indicando la ruta donde extrajiste este paquete:

```powershell
powershell -ExecutionPolicy Bypass -File "C:\RUTA\CanviaATS_Flyway\aplicar_migraciones_flyway.ps1" -RepoPath (Get-Location).Path
```

Si copias la carpeta `CanviaATS_Flyway` dentro de la raíz del repositorio, el comando sería:

```powershell
.\CanviaATS_Flyway\aplicar_migraciones_flyway.ps1
```

El script no cambia ni reemplaza las contraseñas de MySQL o Gmail. Si existe `application-dev.yml`, modifica únicamente `ddl-auto` y agrega la configuración Flyway; conserva el resto del archivo.

## Antes de iniciar Spring Boot

**Haz un respaldo de la base `gestion_talento_ti` desde MySQL Workbench.** No borres la base de datos ni ejecutes `DROP`, `create` o `create-drop`.

Revisa `src/main/resources/application-dev.yml` y confirma que tenga:

```yaml
spring:
  flyway:
    enabled: true
    baseline-on-migrate: true
    baseline-version: 1
    validate-on-migrate: true
    clean-disabled: true
```

Y que Hibernate tenga:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
```

El script ya inserta estas propiedades en los archivos que encuentra. Si tu `application-dev.yml` no existía, créalo copiando `application-dev.example.yml` y coloca tus credenciales locales.

## ¿Qué migración se ejecuta?

- **Base existente y no vacía, sin historial Flyway:** Flyway registra una línea base en la versión 1 y ejecuta V2. Se conservan los datos y las PK/FK/UNIQUE existentes.
- **Base vacía:** Flyway ejecuta V1 para crear las tablas y después V2 para normalizar restricciones y valores predeterminados.
- **Base que ya tiene historial Flyway:** Flyway respeta ese historial. No se debe forzar una nueva línea base ni borrar `flyway_schema_history`.

La V2 presupone que las tablas actuales del proyecto ya existen. Es el caso esperado para la base que ya vienes trabajando en Workbench. Si faltan tablas, no fuerces la migración: primero revisa la estructura.

## Ejecutar y comprobar

Desde la raíz del proyecto:

```powershell
.\mvnw.cmd clean test
```

Si las pruebas terminan correctamente, inicia la aplicación:

```powershell
.\mvnw.cmd spring-boot:run
```

En el log de arranque, busca mensajes de Flyway que indiquen la línea base y la migración aplicada. Después verifica en Workbench:

```sql
USE gestion_talento_ti;

SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;

SELECT TABLE_NAME, CONSTRAINT_NAME, CONSTRAINT_TYPE
FROM information_schema.TABLE_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
ORDER BY TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME;
```

## Advertencias

- Se requiere MySQL 8.0.16 o superior para que `CHECK` se aplique efectivamente.
- Si V2 falla al agregar un CHECK, revisa si hay registros antiguos que incumplen el nuevo rango o catálogo. No borres datos para hacer pasar la migración sin revisar su significado.
- No modifiques V1 o V2 después de ejecutarlas en un entorno compartido. Los cambios futuros deben ir en V3, V4, etc.
- `ddl-auto: validate` ya no crea ni modifica tablas: Flyway es el responsable del esquema.
- El `@Check` añadido a `EvaluacionPreseleccion` documenta en la entidad la regla de `chk_evaluacion_resultado`; la migración SQL es la que la instala en la base existente.
