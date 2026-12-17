# AlmaStock – Sistema de Inventario para Almacenes

AlmaStock es un sistema de inventario para cualquier almacén o supermercado: productos, proveedores, entradas, salidas, ajustes, kardex por producto, alertas de stock bajo y reportes. Tiene tres clientes que comparten la misma API: sitio web, aplicación de escritorio y aplicación móvil.

> **Caso base:** el proyecto parte de *SystemPOS*, un punto de venta en Java + Spring Boot desarrollado previamente. Se transformó en un sistema de inventario: el inventario y el kardex son el centro y las ventas quedan como un tipo de salida.

## 🚀 Características principales

* Backend en **Java 17** + **Spring Boot 3**, vistas web con Thymeleaf
* Base de datos **MySQL 8**
* Kardex: historial de cada entrada, salida y ajuste con stock anterior y resultante
* API REST `/api/v1` para las apps de escritorio y móvil
* Contenedores con **Docker Compose**

---

## 📦 Requisitos previos

Antes de ejecutar el proyecto, es necesario tener instalado:

* **Docker**
* **Docker Compose**
* **Git** (opcional, para clonar el repositorio)

---

## 🐳 Ejecución con Docker

1. Clona el repositorio:

```
git clone https://github.com/TU_USUARIO/TU_REPO.git
cd systempos
```

2. Construye e inicia los contenedores:

```
docker compose -f docker-compose.java.yml up -d --build
```

3. Verifica que los servicios estén levantados:

```
docker compose -f docker-compose.java.yml ps
```

4. Para ver logs de la aplicación Java:

```
docker compose -f docker-compose.java.yml logs -f java-app
```

---

## 🔧 Configuración de Base de Datos

Tu aplicación Spring Boot se conecta usando:

```
jdbc:mysql://mysql:3306/systempos
```

Configura `application.properties` así:

```
spring.datasource.url=jdbc:mysql://mysql:3306/systempos?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=123456
```

> Nota: el nombre del host (`mysql`) debe ser el nombre del servicio definido en Docker Compose.

---

## 🛠 Construcción manual del backend

Si deseas ejecutar la aplicación fuera de Docker:

```
./mvnw clean package
java -jar target/systempos.jar
```

---

## 🗂 Estructura del proyecto

```
systempos/
│
├── src/main/java/...        Código fuente
├── src/main/resources       Configuración
├── docker-compose.java.yml  Servicios en Docker
├── Dockerfile               Imagen del backend
└── README.md                Este archivo
```

---

## 🧪 Pruebas

Puedes probar si el backend está funcionando con:

```
curl http://localhost:8081
```

---

## 📄 Licencia

Este proyecto es de uso personal/educativo. Ajusta la licencia según tus necesidades.

---

## 👤 Autor

Desarrollado por **Esleider Jesús Meza** (*Slade Hermesa*).

```
```

---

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
./mvnw test
```

Las pruebas usan una base H2 en memoria, no necesitan MySQL.
