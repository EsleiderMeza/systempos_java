# AlmaStock – Aplicación de escritorio (JavaFX)

Cliente de escritorio que consume la API REST del backend (`/api/v1`).

## Funciones

- Inicio de sesión con los usuarios del sistema (HTTP Basic)
Los mismos módulos de la web, excepto Usuarios (solo web):

- **Inicio:** indicadores, últimos movimientos y productos que necesitan reposición
- **Inventario:** búsqueda, crear y editar productos (con proveedor y stock inicial), desactivar y kardex
- **Movimientos:** entradas, salidas y ajustes con motivo, cantidad, referencia y detalle
- **Alertas:** stock bajo o agotado, con registro rápido de entrada
- **Proveedores:** agregar, editar y eliminar (si no tiene productos)
- **Reportes:** por rango de fechas, movimientos por motivo, productos con más movimiento, valor por proveedor y exportación CSV

## Ejecutar el ejecutable

Requiere **Java 17 o superior** instalado.

```
java -jar ../entregables/AlmaStock-escritorio.jar
```

En Windows también se puede abrir con doble clic sobre el `.jar`. En la pantalla de inicio escriba la dirección del servidor (por defecto `http://localhost:8081`).

## Compilar desde el código

```
./mvnw package          # genera target/AlmaStock-escritorio.jar (con pruebas)
./mvnw javafx:run       # ejecuta en modo desarrollo
```

## Estructura

```
api/      ClienteApi, transporte HTTP y errores
modelo/   Producto, Movimiento, Proveedor, Motivo, ReporteInventario y resumen
vista/    Login, ventana principal, una clase por página (InicioPagina, InventarioPagina, ...) y diálogos
```
