# Desarrollo local

Guía para levantar NavoStock en tu computadora con un establecimiento de prueba.

## Requisitos

- Java 21 y Maven (NetBeans e IntelliJ ya traen Maven).
- MySQL 8 en `localhost:3306`.

## 1. Crear las bases de datos

En MySQL, ejecuta `docs/sql/bases-desarrollo.sql`. Crea:

- `navostock_central`: registro de establecimientos.
- `ns_laesperanza`: base del establecimiento de prueba «Abarrotes La Esperanza».
- El usuario de MySQL `navostock` con contraseña `navostock` (solo para desarrollo).

## 2. Variables de entorno

| Variable | Valor de ejemplo |
|---|---|
| `NAVO_CENTRAL_DB_URL` | `jdbc:mysql://localhost:3306/navostock_central` |
| `NAVO_CENTRAL_DB_USER` | `navostock` |
| `NAVO_CENTRAL_DB_PASSWORD` | `navostock` |
| `NAVO_INITIAL_PASSWORD` | La contraseña que quieras para los usuarios `admin`, `supervisor` y `cajero` |

En NetBeans: clic derecho en el proyecto → Properties → Actions → Run project → Set Properties, con el formato
`Env.NAVO_CENTRAL_DB_URL=jdbc:mysql://localhost:3306/navostock_central`.

## 3. Primer arranque

```bash
mvn spring-boot:run
```

En el primer arranque, Flyway crea la tabla `tenants` en la base central. Todavía no hay establecimientos, así que
detén la aplicación (Ctrl + C).

## 4. Registrar el establecimiento de prueba

Ejecuta en MySQL el `INSERT` comentado al final de `docs/sql/bases-desarrollo.sql` y vuelve a arrancar. Ahora la
aplicación:

1. Lee los establecimientos activos y aplica las migraciones de cada uno (`db/tenant`).
2. Si definiste `NAVO_INITIAL_PASSWORD`, crea los usuarios `admin`, `supervisor` y `cajero` en los establecimientos que no los tengan.

## 5. Entrar

Abre <http://laesperanza.localhost:8080>. Los navegadores resuelven `*.localhost` a tu propia computadora, así que
no necesitas editar el archivo hosts. Entra con `admin`, `supervisor` o `cajero` y la contraseña de `NAVO_INITIAL_PASSWORD`.

Si abres <http://localhost:8080> sin subdominio, la aplicación responde «El establecimiento no existe»: es el
comportamiento esperado.

## Punto de venta y ticket (Sprint 2)

- **Punto de venta** (`/venta.html`, roles Administrador y Cajero): escanea o busca productos, cobra en efectivo y
  muestra el cambio. Requiere una caja abierta.
- **Ticket** (`/ticket.html?folio=V-000001`): se imprime desde el navegador en 58 u 80 mm. El administrador cambia el
  ancho en la misma pantalla. La reimpresión por folio se hace desde el punto de venta y lleva la leyenda «REIMPRESIÓN».

## Cierre de caja, inventario y cortes (Sprint 3)

- **Caja** (`/caja.html`): con la caja abierta, el cajero captura el efectivo contado y obtiene el corte.
- **Cortes de caja** (`/cortes.html`, supervisor y administrador): lista de cortes con su diferencia y los totales por
  método de pago.
- **Inventario** (`/inventario.html`, supervisor y administrador): entradas de mercancía e historial de existencias.
- **Productos**: el administrador edita y activa o desactiva productos desde la tabla.

## Saltos de línea en Windows

El archivo `.gitattributes` fija el salto de línea LF que exige Checkstyle. Si clonaste el repositorio antes de que
existiera, vuelve a sacar los archivos una sola vez (sin cambios pendientes):

```bash
git rm --cached -r -q . && git reset --hard -q
```

## Pruebas

```bash
mvn verify
```

Ejecuta Checkstyle, las pruebas unitarias y la revisión de cobertura (mínimo 70 % en la capa de servicio).

Las pruebas de integración con dos establecimientos (`TenantIsolationIntegrationTest`) solo corren si defines
`NAVO_IT_MYSQL_URL` (por ejemplo `jdbc:mysql://localhost:3306`), `NAVO_IT_MYSQL_USER` y `NAVO_IT_MYSQL_PASSWORD` con
un usuario que pueda crear bases de datos. En GitHub Actions corren siempre contra un MySQL 8 temporal.
