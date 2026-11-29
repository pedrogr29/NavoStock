# Guía de contribución de NavoStock

Este documento es obligatorio para todo el equipo. Forma parte de la Definición de Terminado (ver `docs/definicion-de-terminado.md`).

## 1. Idioma

| Elemento | Idioma | Ejemplo |
|---|---|---|
| Código: clases, métodos, variables, tablas, columnas, endpoints | Inglés | `SaleService.registerSale()` |
| Comentarios, Javadoc, documentación | Español | `/** Registra una venta y descuenta existencias. */` |
| Textos que ve el usuario | Español | `"El código de barras ya está registrado"` |
| Mensajes de commit | Tipo en inglés, descripción en español | `feat(product): registrar producto [NAV-2]` |

## 2. Java

**Nomenclatura**

- Paquetes por módulo y capa, en minúsculas: `mx.navostock.product.service`.
- Clases e interfaces en `PascalCase`, sustantivos en singular: `Product`, `ProductService`.
- Sufijos por capa: `Controller`, `Service`, `Repository`, `Request`/`Response` (DTO), `Exception`.
- Métodos y variables en `camelCase`; los métodos empiezan con verbo: `registerSale`, `findByBarcode`.
- Constantes en `UPPER_SNAKE_CASE`: `MAX_LOGIN_ATTEMPTS`.
- Booleanos con prefijo `is`, `has` o `can`: `isActive`.

**Formato**

- 4 espacios de sangría, sin tabuladores. Máximo 120 caracteres por línea.
- Llaves en la misma línea (estilo K&R); siempre con llaves, aunque el bloque tenga una línea.
- Una clase pública por archivo. Archivos en UTF-8 con fin de línea LF.
- Sin imports con comodín (`import java.util.*`).
- Métodos de máximo 30 líneas como guía; si crecen, se dividen.

**Reglas de código**

- Montos de dinero con `BigDecimal`, nunca `double` ni `float`.
- Fechas con `java.time`; se guardan en UTC.
- Prohibido `System.out.println`; se usa SLF4J (`log.info`, `log.warn`).
- Prohibido escribir credenciales, contraseñas o tokens en el código: van en variables de entorno.
- Los permisos se validan en el servidor (`@PreAuthorize` o filtro de seguridad), nunca solo ocultando botones.
- Toda consulta usa JPA o parámetros enlazados; nunca concatenar SQL.

El estilo se revisa automáticamente con Checkstyle (`config/checkstyle/checkstyle.xml`) en cada Pull Request.

## 3. API REST

- Rutas en plural y `kebab-case`, con versión: `GET /api/v1/products`, `POST /api/v1/cash-registers/{id}/close`.
- JSON con propiedades en `camelCase`.
- Códigos HTTP correctos: `201` al crear, `400` datos inválidos, `401` sin sesión, `403` sin permiso, `404` no existe, `409` conflicto (por ejemplo, código de barras duplicado).
- Los errores devuelven `{ "code": "BARCODE_DUPLICATED", "message": "El código de barras ya está registrado" }`.

## 4. Base de datos

- Tablas en `snake_case` y plural: `products`, `sale_items`. Columnas en `snake_case`.
- Llave primaria `id BIGINT`. Llaves foráneas `{tabla_en_singular}_id`: `product_id`.
- Todo cambio de estructura es una migración Flyway versionada: `V3__create_cash_registers.sql`. Nunca se edita una migración ya fusionada en `develop`.

## 5. Frontend

- JavaScript con módulos ES, `const`/`let` (nunca `var`), variables y funciones en `camelCase`.
- Archivos en `kebab-case`: `point-of-sale.js`. Clases CSS en `kebab-case`.
- Colores y tipografía solo desde las variables de la guía de marca (azul marino `#102A43`, azul tecnológico `#1677D2`, azul claro `#EAF2F8`, blanco `#FFFFFF`, tipografía Inter).
- Formato con Prettier y revisión con ESLint.

## 6. Pruebas

- Clases de prueba con sufijo `Test`: `SaleServiceTest`.
- Cada criterio de aceptación tiene al menos una prueba, identificada con `@DisplayName("HU-03 CA3: producto no encontrado no modifica el carrito")`.
- Estructura Arrange / Act / Assert (Dado / Cuando / Entonces).

## 7. Ramas, commits y Pull Requests

**Ramas**

| Rama | Propósito | Se crea desde | Se fusiona en |
|---|---|---|---|
| `main` | Versión estable entregada | — | — |
| `develop` | Integración del sprint | `main` | `main` (al cerrar el sprint) |
| `feature/NAV-n-descripcion` | Historia o tarea | `develop` | `develop` |
| `bugfix/NAV-n-descripcion` | Error encontrado durante el sprint | `develop` | `develop` |
| `hotfix/NAV-n-descripcion` | Error urgente en la versión entregada | `main` | `main` y `develop` |

- Prohibido hacer push directo a `main` y `develop` (protegidas en GitHub).
- La clave de Jira (`NAV-n`) va en el nombre de la rama y en cada commit, para que Jira los enlace solos.

**Commits** (Conventional Commits)

```
<tipo>(<módulo>): <descripción en español, en infinitivo> [NAV-n]

feat(sale): registrar venta en efectivo con cálculo de cambio [NAV-3]
fix(cash): corregir cálculo de efectivo esperado con salidas [NAV-21]
test(product): agregar pruebas de código de barras duplicado [NAV-2]
```

Tipos: `feat`, `fix`, `test`, `refactor`, `docs`, `style`, `chore`, `ci`.

**Pull Requests**

- Siempre hacia `develop` (salvo `hotfix`), usando la plantilla del repositorio.
- Requisitos para fusionar: CI en verde, todas las conversaciones resueltas y rama actualizada con `develop`. No se requiere esperar aprobación; cualquier integrante puede dejar comentarios de revisión.
- Se fusiona con *Squash and merge* y se borra la rama.

**Versiones**

- Versionado semántico `MAJOR.MINOR.PATCH`. Al cerrar cada sprint aceptado una vez que el Product Owner acepta el incremento en la Sprint Review, se fusiona `develop` en `main` con un PR y se etiqueta: `v0.1.0` (sprint 1), `v0.2.0` (sprint 2), etc.
