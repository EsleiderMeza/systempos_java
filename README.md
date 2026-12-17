# AlmaStock – Sistema de Inventario para Almacenes

AlmaStock es un sistema de inventario para cualquier bodega, almacén o supermercado. Controla qué entra y qué sale de la bodega y por qué: cada movimiento (entrada, salida o ajuste) queda en el kardex del producto con su motivo y una referencia opcional (factura, remisión o acta).

**Módulos:** Inicio · Inventario (catálogo y existencias) · Movimientos (kardex) · Alertas de stock · Proveedores · Reportes (con exportación CSV) · Usuarios (solo administrador).

**Motivos de movimiento**

| Tipo | Motivos |
|---|---|
| Entrada | Compra, Devolución de cliente, Otra entrada |
| Salida | Venta, Daño, Vencimiento, Devolución a proveedor, Uso interno, Pérdida o robo, Otra salida |
| Ajuste | Conteo físico, Corrección (la cantidad es el nuevo stock total) |

Reglas: el stock solo cambia con movimientos, no se puede sacar más de lo que hay y un producto no se borra, se desactiva para conservar su historial.

Tiene tres clientes que comparten la misma API:

| Entorno | Tecnología | Carpeta |
|---|---|---|
| 🌐 Sitio web + API REST | Java 17, Spring Boot 3, Thymeleaf, MySQL 8 | [`backend/`](backend) |
| 🖥️ Aplicación de escritorio | Java 17, JavaFX | [`escritorio/`](escritorio) |
| 📱 Aplicación móvil | Kotlin, Android, Jetpack Compose | [`movil/`](movil) |

> **Caso base:** el proyecto parte de *SystemPOS*, un punto de venta en Java + Spring Boot desarrollado previamente. Se transformó en un sistema de inventario: se retiraron el carrito, la facturación, los clientes y las opciones de configuración que no funcionaban; el inventario y el kardex son el centro y una venta es solo uno de los motivos de salida.

## 🗂 Estructura del repositorio

```
backend/        Sitio web y API REST (Spring Boot)
escritorio/     Aplicación de escritorio (JavaFX)
movil/          Aplicación Android (Kotlin)
database/       Script SQL inicial
docs/           UML, evidencias de pruebas, métricas e informe de código limpio
entregables/    Ejecutables listos: .jar de escritorio y .apk de Android
docker-compose.yml
```

## 🚀 Ejecutar el sitio web y la API

Requisitos: **Docker** y **Docker Compose**.

```
docker compose up -d --build
```

* Sitio web: http://localhost:8081
* API: http://localhost:8081/api/v1
* MySQL: puerto `3307`, base `almastock_db`

Usuario de demostración: **demo / demo123** (lo crea el perfil `demo`, junto con 5 productos de ejemplo).

Para detenerlo: `docker compose down`.

### Sin Docker (solo Java 17)

Usa una base de datos H2 integrada que se guarda en `backend/datos-local/`. No necesita MySQL.

* Windows: doble clic en `backend\iniciar-local.cmd`
* Linux/macOS: `backend/iniciar-local.sh`

Abre http://localhost:8081 con **demo / demo123**.

## 🖥️ Aplicación de escritorio

Ver [`escritorio/README.md`](escritorio/README.md).

## 📱 Aplicación móvil

Ver [`movil/README.md`](movil/README.md).

## 🔌 API REST de inventario (v1)

La usan la app de escritorio y la app móvil. Autenticación **HTTP Basic** con los mismos usuarios del sistema web.

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/v1/productos?buscar=texto` | Lista o busca productos por nombre o código |
| GET | `/api/v1/productos/{id}` | Detalle de un producto |
| GET | `/api/v1/productos/codigo/{codigo}` | Busca por código (lector de barras) |
| POST | `/api/v1/productos` | Crea un producto |
| PUT | `/api/v1/productos/{id}` | Actualiza datos (el stock solo cambia con movimientos) |
| DELETE | `/api/v1/productos/{id}` | Desactiva un producto (solo ADMIN) |
| GET | `/api/v1/inventario/resumen` | Totales, alertas y valor del inventario |
| GET | `/api/v1/inventario/stock-bajo` | Productos en o bajo el stock mínimo |
| GET | `/api/v1/inventario/sin-stock` | Productos agotados |
| GET | `/api/v1/inventario/movimientos` | Últimos 50 movimientos |
| GET | `/api/v1/inventario/movimientos/producto/{id}` | Kardex de un producto |
| POST | `/api/v1/inventario/movimientos` | Registra `ENTRADA`, `SALIDA` o `AJUSTE` con su motivo |
| GET | `/api/v1/inventario/motivos` | Catálogo de motivos (código, etiqueta, tipo) |
| GET | `/api/v1/proveedores` | Lista de proveedores |
| GET | `/api/v1/reportes/resumen?desde=AAAA-MM-DD&hasta=AAAA-MM-DD` | Entradas, salidas por motivo, productos más movidos y valor por proveedor (por defecto, últimos 30 días) |

Ejemplo de movimiento (`categoria`, `referencia` y `motivo` son opcionales; sin categoría se usa “Otra entrada”, “Otra salida” o “Conteo físico”):

```json
{ "productoId": 1, "tipo": "SALIDA", "cantidad": 3, "categoria": "VENCIMIENTO",
  "referencia": "ACTA-07", "motivo": "Lote vencido en estantería" }
```

Errores: `400` datos inválidos, `401` sin credenciales, `403` sin permiso, `404` no existe, `422` regla de negocio (por ejemplo stock insuficiente).

## 🧪 Pruebas

```
cd backend
./mvnw test
```

Las pruebas usan una base H2 en memoria, no necesitan MySQL. Las evidencias y reportes quedan en [`docs/`](docs/README.md).
