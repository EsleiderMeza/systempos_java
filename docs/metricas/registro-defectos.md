# Registro de defectos – AlmaStock

Base para la métrica de proceso "defectos detectados por fase" (ISO 29119 / ISO 9001: no conformidades y acciones correctivas).

| ID | Fecha | Fase en que se detectó | Componente | Descripción | Severidad | Corrección | Prueba que lo cubre |
|---|---|---|---|---|---|---|---|
| D-01 | 2026-12-16 | Análisis del código base | Backend | `InventarioService` lanzaba `RuntimeException` genérica y filtraba en memoria con `findAll()` | Media | Excepciones propias y consultas en base de datos | `InventarioServiceTest` |
| D-02 | 2026-12-16 | Análisis del código base | Web | Menú lateral copiado en 11 vistas (duplicidad) | Baja | Fragmento Thymeleaf único | Revisión manual |
| D-03 | 2026-12-16 | Análisis del código base | Base de datos | Script SQL con correos personales reales (riesgo ISO 27001) | Alta | Datos anonimizados | Revisión manual |
| D-04 | 2026-12-16 | Pruebas de sistema (PC del equipo) | API | Sin credenciales la API redirigía al login (302) en vez de responder 401 | Media | `/error` público en la configuración de seguridad | `ApiSeguridadServidorTest` |

Agregue una fila por cada defecto nuevo, indicando la fase: análisis, desarrollo, pruebas unitarias, pruebas de integración, pruebas de sistema o aceptación.
