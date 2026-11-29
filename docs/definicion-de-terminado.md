# Definición de Terminado (DoD)

Una historia de usuario está **terminada** solo cuando cumple todos los puntos:

## Código
- [ ] Cumple las convenciones de `CONTRIBUTING.md` y Checkstyle no reporta errores.
- [ ] No contiene credenciales, `System.out` ni código comentado sin usar.
- [ ] Los permisos de la funcionalidad se validan en el servidor.

## Pruebas
- [ ] Cada criterio de aceptación tiene al menos una prueba automatizada que pasa.
- [ ] Cobertura de líneas de la capa de servicio igual o mayor a 70 % (JaCoCo).
- [ ] Si la historia lee o escribe datos de un establecimiento, tiene prueba de aislamiento (el establecimiento A no ve datos del B).
- [ ] Otro integrante, distinto del autor, verificó manualmente los criterios de aceptación en el ambiente de pruebas.
- [ ] No hay errores de severidad Crítica o Alta abiertos en Jira asociados a la historia.

## Versionado
- [ ] El trabajo está en una rama `feature/NAV-n-…` y se fusionó en `develop` mediante un Pull Request aprobado, con CI en verde.
- [ ] La rama se eliminó después de fusionarse.

## Producto
- [ ] La interfaz coincide con el prototipo aprobado (o el cambio fue aprobado por el Product Owner).
- [ ] El Product Owner aceptó la historia en la Sprint Review y la incidencia está en «Terminado» en Jira.
