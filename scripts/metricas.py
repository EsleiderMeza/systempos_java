#!/usr/bin/env python3
"""
Genera docs/metricas/metricas-producto.md con métricas de producto y de proceso:
tamaño, complejidad ciclomática (lizard), pruebas (JUnit) y cobertura (JaCoCo).

Uso (desde la raíz del repositorio, después de compilar y probar):
    pip install lizard
    (cd backend && ./mvnw verify) ; (cd escritorio && ./mvnw verify)
    (cd movil && ./gradlew testDebugUnitTest)
    python3 scripts/metricas.py [ruta-codigo-original]
"""
import csv
import glob
import subprocess
import sys
import xml.etree.ElementTree as ET
from datetime import date
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
COMPONENTES = {
    "Backend (web + API)": ("backend/src/main/java", "backend/target/surefire-reports/TEST-*.xml",
                            "backend/target/site/jacoco/jacoco.csv"),
    "Escritorio (JavaFX)": ("escritorio/src/main/java", "escritorio/target/surefire-reports/TEST-*.xml",
                            "escritorio/target/site/jacoco/jacoco.csv"),
    "Móvil (Kotlin)": ("movil/app/src/main/java", "movil/app/build/test-results/testDebugUnitTest/TEST-*.xml",
                       None),
}
UMBRAL_CCN = 10


def complejidad(ruta):
    salida = subprocess.run(["lizard", "-l", "java", "-l", "kotlin", "--csv", str(ruta)],
                            capture_output=True, text=True, check=False).stdout
    funciones = [fila for fila in csv.reader(salida.splitlines()) if len(fila) > 7]
    nloc = sum(int(f[0]) for f in funciones)
    ccn = [int(f[1]) for f in funciones]
    mayor = max(funciones, key=lambda f: int(f[1]), default=None)
    return {
        "funciones": len(funciones),
        "nloc": nloc,
        "ccn_prom": sum(ccn) / len(ccn) if ccn else 0,
        "ccn_max": int(mayor[1]) if mayor else 0,
        "ccn_max_fn": mayor[7] if mayor else "-",
        "sobre_umbral": sum(1 for c in ccn if c > UMBRAL_CCN),
    }


def pruebas(patron):
    total = fallos = 0
    for archivo in glob.glob(str(RAIZ / patron)):
        suite = ET.parse(archivo).getroot()
        total += int(suite.get("tests", 0))
        fallos += int(suite.get("failures", 0)) + int(suite.get("errors", 0))
    return total, fallos


def cobertura(ruta_csv):
    if not ruta_csv or not (RAIZ / ruta_csv).exists():
        return None
    filas = list(csv.DictReader(open(RAIZ / ruta_csv, encoding="utf-8")))
    cubiertas = sum(int(f["LINE_COVERED"]) for f in filas)
    perdidas = sum(int(f["LINE_MISSED"]) for f in filas)
    return 100 * cubiertas / max(1, cubiertas + perdidas)


def main():
    lineas = [f"# Reporte métrico de producto y proceso – AlmaStock",
              "", f"Generado el {date.today().isoformat()} con `scripts/metricas.py`.", "",
              "| Componente | Funciones | Líneas de código | CCN promedio | CCN máximo (función) "
              f"| Funciones con CCN > {UMBRAL_CCN} | Pruebas | Fallidas | Cobertura de líneas |",
              "|---|---|---|---|---|---|---|---|---|"]
    for nombre, (codigo, patron_pruebas, jacoco) in COMPONENTES.items():
        c = complejidad(RAIZ / codigo)
        total, fallos = pruebas(patron_pruebas)
        cob = cobertura(jacoco)
        lineas.append(f"| {nombre} | {c['funciones']} | {c['nloc']} | {c['ccn_prom']:.1f} | "
                      f"{c['ccn_max']} ({c['ccn_max_fn']}) | {c['sobre_umbral']} | {total} | {fallos} | "
                      f"{'n/d' if cob is None else f'{cob:.1f} %'} |")

    if len(sys.argv) > 1:
        c = complejidad(Path(sys.argv[1]))
        lineas += ["", "## Línea base: código original (SystemPOS)", "",
                   "| Funciones | Líneas de código | CCN promedio | CCN máximo | Pruebas con aserciones |",
                   "|---|---|---|---|---|",
                   f"| {c['funciones']} | {c['nloc']} | {c['ccn_prom']:.1f} | {c['ccn_max']} ({c['ccn_max_fn']}) | 0 |"]

    lineas += ["", "**CCN** = complejidad ciclomática de McCabe por función. "
               f"Se toma {UMBRAL_CCN} como umbral máximo recomendado."]
    destino = RAIZ / "docs/metricas/metricas-producto.md"
    destino.parent.mkdir(parents=True, exist_ok=True)
    destino.write_text("\n".join(lineas) + "\n", encoding="utf-8")
    print(destino.read_text(encoding="utf-8"))


if __name__ == "__main__":
    main()
