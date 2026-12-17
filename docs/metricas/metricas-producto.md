# Reporte métrico de producto y proceso – AlmaStock

Generado el 2026-12-17 con `scripts/metricas.py`.

| Componente | Funciones | Líneas de código | CCN promedio | CCN máximo (función) | Funciones con CCN > 10 | Pruebas | Fallidas | Cobertura de líneas |
|---|---|---|---|---|---|---|---|---|
| Backend (web + API) | 151 | 1122 | 1.4 | 9 (InventarioService::calcularStockResultante) | 0 | 16 | 0 | 24.2 % |
| Escritorio (JavaFX) | 75 | 469 | 1.6 | 6 (ClienteApi::extraerMensajeError) | 0 | 6 | 0 | 15.0 % |
| Móvil (Kotlin) | 33 | 301 | 2.0 | 6 (mensajeDeError) | 0 | 5 | 0 | n/d |

## Línea base: código original (SystemPOS)

| Funciones | Líneas de código | CCN promedio | CCN máximo | Pruebas con aserciones |
|---|---|---|---|---|
| 106 | 878 | 1.5 | 5 (VentaController::registrarVenta) | 0 |

**CCN** = complejidad ciclomática de McCabe por función. Se toma 10 como umbral máximo recomendado.
