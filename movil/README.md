# AlmaStock – Aplicación móvil (Android, Kotlin)

App Android hecha con Kotlin y Jetpack Compose que consume la API REST del backend (`/api/v1`).

## Funciones

- Inicio de sesión con los usuarios del sistema
- Indicadores del inventario (productos, stock bajo, agotados, valor)
- Lista de productos con búsqueda y estado (OK, stock bajo, agotado)
- Pestaña de alertas de stock
- Detalle del producto con registro de entradas, salidas y ajustes
- Kardex del producto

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
