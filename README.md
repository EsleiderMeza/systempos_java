# AlmaStock – Sistema de Inventario para Almacenes

AlmaStock es un sistema de inventario para cualquier almacén o supermercado: productos, proveedores, entradas, salidas, ajustes, kardex por producto, alertas de stock bajo y reportes. Tiene tres clientes que comparten la misma API:

| Entorno | Tecnología | Carpeta |
|---|---|---|
| 🌐 Sitio web + API REST | Java 17, Spring Boot 3, Thymeleaf, MySQL 8 | [`backend/`](backend) |
| 🖥️ Aplicación de escritorio | Java 17, JavaFX | [`escritorio/`](escritorio) |
| 📱 Aplicación móvil | Kotlin, Android, Jetpack Compose | [`movil/`](movil) |

> **Caso base:** el proyecto parte de *SystemPOS*, un punto de venta en Java + Spring Boot desarrollado previamente. Se transformó en un sistema de inventario: el inventario y el kardex son el centro y las ventas quedan como un tipo de salida.

## 🗂 Estructura del repositorio

```
backend/        Sitio web y API REST (Spring Boot)
escritorio/     Aplicación de escritorio (JavaFX)
movil/          Aplicación Android (Kotlin)
database/       Script SQL inicial
docs/           Diagramas UML, evidencias de pruebas y reportes métricos
entregables/    Ejecutables listos: .jar/.exe de escritorio y .apk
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
| POST | `/api/v1/inventario/movimientos` | Registra `ENTRADA`, `SALIDA` o `AJUSTE` |

Ejemplo de movimiento:

```json
{ "productoId": 1, "tipo": "ENTRADA", "cantidad": 24, "motivo": "Compra a proveedor" }
```

Errores: `400` datos inválidos, `401` sin credenciales, `403` sin permiso, `404` no existe, `422` regla de negocio (por ejemplo stock insuficiente).

## 🧪 Pruebas

```
cd backend
./mvnw test
```

Las pruebas usan una base H2 en memoria, no necesitan MySQL. Las evidencias y reportes quedan en [`docs/`](docs).
