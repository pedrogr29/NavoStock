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
| `NAVO_INITIAL_PASSWORD` | La contraseña que quieras para los usuarios `admin` y `cajero` |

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
2. Si definiste `NAVO_INITIAL_PASSWORD`, crea los usuarios `admin` y `cajero` en los establecimientos sin usuarios.

## 5. Entrar

Abre <http://laesperanza.localhost:8080>. Los navegadores resuelven `*.localhost` a tu propia computadora, así que
no necesitas editar el archivo hosts. Entra con `admin` o `cajero` y la contraseña de `NAVO_INITIAL_PASSWORD`.

Si abres <http://localhost:8080> sin subdominio, la aplicación responde «El establecimiento no existe»: es el
comportamiento esperado.

## Pruebas

```bash
mvn verify
```

Ejecuta Checkstyle, las pruebas unitarias y la revisión de cobertura (mínimo 70 % en la capa de servicio).
