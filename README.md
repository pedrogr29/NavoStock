# NavoStock

Plataforma web SaaS multiempresa de inventario, punto de venta y caja para pequeños y medianos comercios.

> *Controla tu negocio. Impulsa su crecimiento.*

## Estado

Versión 1.0 del producto mínimo viable, construida en tres sprints de Scrum. Ver el tablero en Jira, proyecto **NAV**.

| Sprint | Versión | Historias |
|---|---|---|
| Sprint 1 | `v0.1.0` | Iniciar sesión por establecimiento (NAV-1), registrar producto (NAV-2), abrir caja (NAV-4) |
| Sprint 2 | `v0.2.0` | Registrar venta en el punto de venta (NAV-3), imprimir y reimprimir ticket (NAV-7) |
| Sprint 3 | `v1.0.0` | Cerrar caja y corte (NAV-5), entrada de inventario (NAV-6), editar o desactivar producto (NAV-12) |

## Funciones por rol

| Rol | Pantallas |
|---|---|
| Administrador | Productos (alta, edición, activación), Inventario, Caja, Punto de venta, Cortes de caja |
| Supervisor | Productos (consulta), Inventario, Cortes de caja |
| Cajero | Caja (apertura y cierre), Punto de venta, tickets |

## Arquitectura

Monolito modular en Spring Boot con una base de datos MySQL por establecimiento:

- `tenant`: identifica el establecimiento por el subdominio y enruta cada solicitud a su base de datos.
- `auth`, `product`, `inventory`, `cash`, `sale`, `settings`, `audit`: un paquete por módulo de negocio, cada uno con
  sus capas `model`, `repository`, `dto`, `service` y `controller`.
- `common`: seguridad (sesión, CSRF y permisos por rol) y formato único de errores de la API.
- `src/main/resources/static`: pantallas en HTML, CSS y JavaScript que consumen la API REST `/api/v1`.
- `src/main/resources/db`: migraciones de Flyway de la base central y de cada establecimiento.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 3, Spring Data JPA, Spring Security, API REST |
| Base de datos | MySQL 8 (una base por establecimiento + base central), migraciones con Flyway |
| Frontend | HTML, CSS y JavaScript |
| Pruebas | JUnit 5, Mockito, MockMvc, MySQL 8 en GitHub Actions, JaCoCo |
| Herramientas | GitHub (código y CI), Jira (Kanban y seguimiento de errores), Checkstyle |

## Cómo ejecutar

```bash
mvn verify            # compila, revisa estilo, ejecuta pruebas y cobertura
mvn spring-boot:run   # levanta la aplicación
```

Variables de entorno: `NAVO_CENTRAL_DB_URL`, `NAVO_CENTRAL_DB_USER`, `NAVO_CENTRAL_DB_PASSWORD` y, en desarrollo,
`NAVO_INITIAL_PASSWORD` para crear los usuarios de prueba `admin`, `supervisor` y `cajero`. La guía completa está en
[docs/desarrollo-local.md](docs/desarrollo-local.md). Nunca se suben credenciales al repositorio.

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
