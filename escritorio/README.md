# AlmaStock – Aplicación de escritorio (JavaFX)

Cliente de escritorio que consume la API REST del backend (`/api/v1`).

## Funciones

- Inicio de sesión con los usuarios del sistema (HTTP Basic)
- Indicadores: total de productos, stock bajo, agotados y valor del inventario
- Inventario con búsqueda por nombre o código, y resaltado de alertas
- Registro de entradas, salidas y ajustes
- Kardex por producto
- Creación de productos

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
modelo/   Producto, Movimiento, ResumenInventario
vista/    Login, ventana principal y diálogos
```
