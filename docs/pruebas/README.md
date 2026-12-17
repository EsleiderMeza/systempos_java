# Evidencias de pruebas – AlmaStock

Plan y resultados de pruebas según ISO/IEC/IEEE 29119 (proceso, documentación y técnicas de prueba).
Fecha de la última ejecución: 17/12/2026. Todas las pruebas pasan.

## 1. Resumen de ejecución

| Componente | Herramienta | Casos | Fallidos | Cobertura de líneas | Reporte |
|---|---|---|---|---|---|
| Backend (web + API) | JUnit 5, Spring Boot Test, MockMvc, H2 | 54 | 0 | 75,9 % (JaCoCo) | `reportes/junit-backend/`, `reportes/cobertura-backend.csv` |
| Escritorio (JavaFX) | JUnit 5 con transporte HTTP simulado | 10 | 0 | 8,6 % (solo cliente API; las vistas se prueban manualmente) | `reportes/junit-escritorio/`, `reportes/cobertura-escritorio.csv` |
| Móvil (Android) | JUnit 4 + MockWebServer (OkHttp) | 9 | 0 | n/d | `reportes/junit-movil/` |
| **Total** | | **73** | **0** | | |

Cómo repetirlas:

```bash
cd backend && ./mvnw verify          # pruebas + reporte JaCoCo en target/site/jacoco
cd escritorio && ./mvnw verify
cd movil && ./gradlew testDebugUnitTest
```

El pipeline `.gitlab-ci.yml` ejecuta las mismas pruebas en cada push y publica los reportes JUnit y de cobertura.

## 2. Niveles y técnicas de prueba (ISO 29119-4)

| Nivel | Qué se prueba | Técnica | Clases de prueba |
|---|---|---|---|
| Unitario | Reglas de negocio del kardex, productos, usuarios y reportes | Partición de equivalencia y valores límite (cantidad 0, stock exacto, precio negativo, fechas invertidas) | `InventarioServiceTest`, `ProductoServiceTest`, `UsuarioServiceTest`, `ReporteServiceTest` |
| Integración | API REST `/api/v1` con base H2, seguridad HTTP Basic y códigos de error | Pruebas basadas en requisitos (cada endpoint y código 200/201/400/401/403/404/422) | `InventarioApiIntegrationTest`, `ApiSeguridadServidorTest` |
| Sistema (web) | Cada módulo de la web con sesión de administrador y de operador | Pruebas de escenario con MockMvc | `PaginasWebTest` |
| Integración de clientes | Escritorio y móvil contra un servidor simulado | Pruebas de contrato (JSON, métodos HTTP, mensajes de error) | `ClienteApiTest`, `ApiClienteTest` |
| Sistema / aceptación | Recorrido completo de los 7 módulos en web y escritorio | Pruebas exploratorias con capturas | `capturas/` |

## 3. Casos de prueba principales

| ID | Requisito | Caso | Resultado esperado | Prueba automatizada | Estado |
|---|---|---|---|---|---|
| CP-01 | Una entrada suma stock | Entrada de 10 unidades a un producto con 5 | Stock 15 y movimiento en el kardex | `entradaSumaStock` | Pasa |
| CP-02 | Una salida resta stock | Salida de 3 unidades | Stock baja y queda el motivo | `salidaRestaStock` | Pasa |
| CP-03 | No se puede sacar más de lo que hay | Salida mayor al stock | Error "stock insuficiente" (API 422) | `salidaMayorAlStockFalla`, `salidaSinStockSuficienteResponde422` | Pasa |
| CP-04 | El ajuste fija el stock al conteo físico | Ajuste a 7 | Stock 7 | `ajusteFijaStock` | Pasa |
| CP-05 | El motivo debe corresponder al tipo | Entrada con motivo "Venta" | Error de validación | `motivoQueNoCorrespondeAlTipo`, `motivoEquivocadoMuestraError` | Pasa |
| CP-06 | Editar un producto no cambia el stock | Editar nombre y precio | Stock igual; solo cambia con movimientos | `editarConservaStock`, `crearProductoConStockInicialYEditarSinCambiarStock` | Pasa |
| CP-07 | El stock inicial queda como compra | Crear producto con stock 20 | Entrada "Compra" de 20 en el kardex | `stockInicialComoEntrada` | Pasa |
| CP-08 | Eliminar = desactivar | Desactivar un producto | Sale de alertas y no admite movimientos | `desactivar`, `productoInactivo` | Pasa |
| CP-09 | Código de producto único | Crear dos productos con el mismo código | Error de validación | `codigoDuplicado` | Pasa |
| CP-10 | La API exige autenticación | Llamar sin credenciales o con clave errada | 401 | `sinCredencialesResponde401`, `apiConCredencialesInvalidasResponde401`, `loginConClaveIncorrectaResponde401` | Pasa |
| CP-11 | Solo el administrador desactiva o gestiona usuarios | Operador intenta entrar a Usuarios o desactivar | 403 | `soloAdminPuedeDesactivarProductos`, `unOperadorNoEntraAUsuarios` | Pasa |
| CP-12 | Reporte por motivo y exportación CSV | Consultar rango de fechas y exportar | Totales por motivo y archivo CSV | `agrupaPorMotivo`, `exportaCsv`, `exportarReporteCsv` | Pasa |
| CP-13 | Fechas inválidas no rompen el sistema | Parámetro de fecha mal escrito | 400 con mensaje, no 500 | `catalogoDeMotivosYFechaInvalida` | Pasa |
| CP-14 | Al editar un usuario sin clave nueva se conserva la clave | Editar nombre | El usuario sigue pudiendo entrar | `editarSinClaveConservaHash` | Pasa |
| CP-15 | Los clientes muestran errores claros | Servidor apagado o clave errada | Mensaje en español, sin cerrarse la app | `sinConexionDaMensajeClaro`, `credencialesIncorrectas` | Pasa |

Los defectos encontrados durante las pruebas están en [`../metricas/registro-defectos.md`](../metricas/registro-defectos.md).

## 4. Capturas de pantalla (pruebas de sistema)

Tomadas el 17/12/2026 con los datos de demostración (perfil `demo`).

**Web:** [inicio](capturas/web/inicio.png) · [inventario](capturas/web/inventario.png) · [kardex](capturas/web/kardex.png) · [movimientos](capturas/web/movimientos.png) · [alertas](capturas/web/alertas.png) · [proveedores](capturas/web/proveedores.png) · [reportes](capturas/web/reportes.png) · [usuarios](capturas/web/usuarios.png) · [login](capturas/web/login.png)

**Escritorio:** [inicio](capturas/escritorio/inicio.png) · [inventario](capturas/escritorio/inventario.png) · [movimientos](capturas/escritorio/movimientos.png) · [alertas](capturas/escritorio/alertas.png) · [proveedores](capturas/escritorio/proveedores.png) · [reportes](capturas/escritorio/reportes.png) · [fila seleccionada](capturas/escritorio/fila-seleccionada.png)

**Móvil:** pendiente de captura desde un celular con `entregables/AlmaStock.apk` instalado.

![Inventario web](capturas/web/inventario.png)
![Movimientos escritorio](capturas/escritorio/movimientos.png)
