# Registro de defectos – AlmaStock

Base para la métrica de proceso "defectos detectados por fase" (ISO 29119 / ISO 9001: no conformidades y acciones correctivas).

| ID | Fecha | Fase en que se detectó | Componente | Descripción | Severidad | Corrección | Prueba que lo cubre |
|---|---|---|---|---|---|---|---|
| D-01 | 2026-12-16 | Análisis del código base | Backend | `InventarioService` lanzaba `RuntimeException` genérica y filtraba en memoria con `findAll()` | Media | Excepciones propias y consultas en base de datos | `InventarioServiceTest` |
| D-02 | 2026-12-16 | Análisis del código base | Web | Menú lateral copiado en 11 vistas (duplicidad) | Baja | Fragmento Thymeleaf único | Revisión manual |
| D-03 | 2026-12-16 | Análisis del código base | Base de datos | Script SQL con correos personales reales (riesgo ISO 27001) | Alta | Datos anonimizados | Revisión manual |
| D-04 | 2026-12-16 | Pruebas de sistema (PC del equipo) | API | Sin credenciales la API redirigía al login (302) en vez de responder 401 | Media | `/error` público en la configuración de seguridad | `ApiSeguridadServidorTest` |
| D-05 | 2026-12-17 | Análisis del código base | Web / Usuarios | Al editar un usuario se volvía a cifrar el hash guardado y el usuario quedaba sin poder entrar | Alta | Solo se cifra cuando se escribe una contraseña nueva | `UsuarioServiceTest` |
| D-06 | 2026-12-17 | Análisis del código base | Web / Productos | El formulario de edición permitía cambiar el stock sin dejar movimiento en el kardex | Alta | El stock solo cambia con movimientos; el stock inicial entra como compra | `ProductoServiceTest` |
| D-07 | 2026-12-17 | Análisis del código base | Web / Configuración | Opciones de seguridad, respaldo y restauración visibles pero sin funcionalidad | Media | Se retiraron del menú; se agregó el módulo Usuarios con control por rol | `PaginasWebTest` |
| D-08 | 2026-12-17 | Análisis del código base | Web | Eliminación de registros con enlaces GET (se podía borrar abriendo un enlace) | Media | Acciones con POST y protección CSRF; productos se desactivan | `PaginasWebTest` |
| D-09 | 2026-12-17 | Pruebas de integración | API | Un parámetro de fecha faltante o mal escrito respondía 500 en vez de 400 | Baja | Manejo de parámetros inválidos en `ApiExceptionHandler` | `InventarioApiIntegrationTest` |
| D-10 | 2026-12-17 | Revisión de código limpio | API / Login | `/api/login` dejaba entrar a usuarios inactivos y ocultaba cualquier error con un `catch (Exception)` | Media | Se valida el estado del usuario, datos faltantes responden 400 y se quitó el `catch` genérico | `ApiSeguridadServidorTest` |

Agregue una fila por cada defecto nuevo, indicando la fase: análisis, desarrollo, pruebas unitarias, pruebas de integración, pruebas de sistema o aceptación.
