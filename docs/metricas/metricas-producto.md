# Reporte métrico de producto y proceso – AlmaStock

Generado el 2026-12-17 con `scripts/metricas.py`.

| Componente | Funciones | Líneas de código | CCN promedio | CCN máximo (función) | Funciones con CCN > 10 | Pruebas | Fallidas | Cobertura de líneas |
|---|---|---|---|---|---|---|---|---|
| Backend (web + API) | 159 | 1002 | 1.6 | 9 (ProductoService::validar) | 0 | 54 | 0 | 75.9 % |
| Escritorio (JavaFX) | 166 | 1250 | 1.8 | 8 (ProductoDialogo::mostrar) | 0 | 10 | 0 | 8.6 % |
| Móvil (Kotlin) | 94 | 920 | 2.1 | 8 (PantallaSeccion) | 0 | 9 | 0 | n/d |

## Línea base: código original (SystemPOS)

| Funciones | Líneas de código | CCN promedio | CCN máximo | Pruebas con aserciones |
|---|---|---|---|---|
| 107 | 880 | 1.4 | 5 (VentaController::registrarVenta) | 0 |

**CCN** = complejidad ciclomática de McCabe por función. Se toma 10 como umbral máximo recomendado.
