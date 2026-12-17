# AlmaStock – Aplicación móvil (Android, Kotlin)

App Android hecha con Kotlin y Jetpack Compose que consume la API REST del backend (`/api/v1`).

## Funciones

- Inicio de sesión con los usuarios del sistema
Barra inferior con Inicio, Inventario, Movimientos, Alertas y Más (Proveedores y Reportes):

- **Inicio:** indicadores, últimos movimientos y productos por reponer
- **Inventario:** búsqueda, crear y editar productos, desactivar, detalle y kardex
- **Movimientos:** entradas, salidas y ajustes con motivo y referencia
- **Alertas:** stock bajo o agotado
- **Proveedores:** agregar, editar y eliminar
- **Reportes:** últimos 7, 30 o 90 días, por motivo y por producto, y compartir el CSV

## Instalar el .apk

1. Copie `../entregables/AlmaStock.apk` al celular (Android 7.0 o superior).
2. Ábralo y permita "instalar apps de origen desconocido" si el celular lo pide.

## Conectar con el servidor

El celular y el computador donde corre el backend deben estar en la **misma red WiFi**.

- En la pantalla de inicio escriba `http://IP-DEL-PC:8081` (por ejemplo `http://192.168.1.10:8081`). En Windows la IP se ve con el comando `ipconfig`.
- En el emulador de Android Studio use la dirección por defecto `http://10.0.2.2:8081`.
- Usuario de demostración: `demo` / `demo123`.

## Compilar desde el código

Requiere Android SDK (o abrir la carpeta con Android Studio).

```
./gradlew testDebugUnitTest     # pruebas unitarias
./gradlew assembleRelease       # genera app/build/outputs/apk/release/app-release.apk
```

## Estructura

```
datos/   ApiCliente (OkHttp + kotlinx.serialization) y modelos
ui/      InventarioViewModel (estado de la pantalla) y pantallas Compose
```
