"""Escribe en el resumen de GitHub Actions las pruebas, la cobertura por paquete y los tiempos de respuesta."""
import csv
import glob
import os
import xml.etree.ElementTree as ET


def pruebas():
    total = fallas = omitidas = 0
    tiempo = 0.0
    filas = []
    for archivo in sorted(glob.glob("target/surefire-reports/TEST-*.xml")):
        suite = ET.parse(archivo).getroot()
        t, f, e, s = (int(suite.get(k, 0)) for k in ("tests", "failures", "errors", "skipped"))
        total, fallas, omitidas = total + t, fallas + f + e, omitidas + s
        tiempo += float(suite.get("time", 0))
        filas.append(f"| {suite.get('name').split('.')[-1]} | {t} | {f + e} | {s} | {float(suite.get('time', 0)):.2f} |")
    print("## Pruebas automatizadas\n")
    print(f"**{total} pruebas**: {total - fallas - omitidas} pasan, {fallas} fallan, {omitidas} omitidas "
          f"({tiempo:.1f} s).\n")
    print("| Clase de prueba | Pruebas | Fallas | Omitidas | Tiempo (s) |\n|---|---|---|---|---|")
    print("\n".join(filas) + "\n")


def cobertura():
    ruta = "target/site/jacoco/jacoco.csv"
    if not os.path.exists(ruta):
        return
    paquetes = {}
    for fila in csv.DictReader(open(ruta, encoding="utf-8")):
        cubiertas, perdidas = paquetes.get(fila["PACKAGE"], (0, 0))
        paquetes[fila["PACKAGE"]] = (cubiertas + int(fila["LINE_COVERED"]), perdidas + int(fila["LINE_MISSED"]))
    print("## Cobertura de líneas (JaCoCo)\n")
    print("| Paquete | Líneas cubiertas | Líneas totales | Cobertura |\n|---|---|---|---|")
    total_c = total_t = 0
    for paquete, (c, p) in sorted(paquetes.items()):
        total_c, total_t = total_c + c, total_t + c + p
        print(f"| {paquete} | {c} | {c + p} | {100 * c / max(c + p, 1):.1f} % |")
    print(f"| **Total** | **{total_c}** | **{total_t}** | **{100 * total_c / max(total_t, 1):.1f} %** |\n")


pruebas()
cobertura()
if os.path.exists("target/rendimiento.md"):
    print(open("target/rendimiento.md", encoding="utf-8").read())
