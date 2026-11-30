# NavoStock

Plataforma web SaaS multiempresa de inventario, punto de venta y caja para pequeños y medianos comercios.

> *Controla tu negocio. Impulsa su crecimiento.*

## Estado

Fase de desarrollo inicial (Sprint 1). Ver el tablero en Jira, proyecto **NAV**.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 3, Spring Data JPA, Spring Security, API REST |
| Base de datos | MySQL 8 (una base por establecimiento + base central), migraciones con Flyway |
| Frontend | HTML, CSS y JavaScript (PWA para operación sin conexión) |
| Pruebas | JUnit 5, Mockito, Testcontainers, JaCoCo |
| Herramientas | GitHub (código y CI), Jira (Kanban y seguimiento de errores), Figma |

## Cómo ejecutar

```bash
mvn verify            # compila, ejecuta pruebas y revisa estilo
mvn spring-boot:run   # levanta la aplicación (requiere variables de entorno de la BD)
```

Variables de entorno requeridas: `NAVO_DB_URL`, `NAVO_DB_USER`, `NAVO_DB_PASSWORD`. Nunca se suben credenciales al repositorio.

## Cómo contribuir

Lee [CONTRIBUTING.md](CONTRIBUTING.md) antes de tu primer commit. Resumen: `git pull`, commits pequeños con la clave
de Jira (`feat(product): registrar producto [NAV-2]`), `mvn verify` y `git push` a `main`.

Los errores se reportan en **Jira** con el tipo de incidencia *Error*.

## Equipo

| Integrante | Rol |
|---|---|
| Roberto Gallegos Borbón | Product Owner |
| Hiddekel Yocupicio Ruiz | Scrum Master |
| Juan Pedro Gastélum Romero | Developer |
| Carlos Daniel Arce Ruelas | Developer |
