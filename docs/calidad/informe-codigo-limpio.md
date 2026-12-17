# Informe de código limpio – AlmaStock

Compara el código base original (SystemPOS, commit `c48558e`) con AlmaStock (rama `almastock`).
Criterios: *Clean Code* (Robert C. Martin), principios SOLID y la característica de **mantenibilidad** de ISO/IEC 25010 (modularidad, reusabilidad, analizabilidad, modificabilidad y capacidad de prueba).

Herramientas: `lizard` (complejidad ciclomática y tamaño de funciones), JaCoCo (cobertura), búsquedas con `grep` sobre el código y revisión manual. Las cifras se repiten con `scripts/metricas.py`.

## 1. Resultado general

| Indicador | SystemPOS (original) | AlmaStock | Cómo se midió |
|---|---|---|---|
| Inyección por campo `@Autowired` | 31 | 0 | `grep -rn "@Autowired" src/main` |
| `new RuntimeException(...)` genéricas | 15 | 0 | `grep -rn "new RuntimeException"` |
| `catch (Exception e)` que ocultan errores | 20 | 0 | `grep -rn "catch (Exception"` |
| Borrados por enlace GET | 4 | 0 | `@GetMapping(".../eliminar/...")` |
| Vistas con el menú lateral copiado | 11 | 1 fragmento compartido | plantillas Thymeleaf |
| Excepciones de negocio propias | 0 | 3 | paquete `exception` |
| Funciones con complejidad (CCN) > 10 | 0 | 0 en las 3 apps | `lizard` |
| CCN máximo | 5 | 9 (backend), 8 (escritorio), 8 (móvil) | `lizard` |
| Pruebas automatizadas con aserciones | 0 | 73 | JUnit |
| Cobertura de líneas del backend | 0 % | 75,9 % | JaCoCo |

El CCN máximo subió de 5 a 9 porque las reglas de negocio nuevas (validación de producto, motivo según tipo de movimiento) viven ahora en el servicio y no en el controlador; sigue por debajo del umbral de 10.

## 2. Hallazgos y correcciones

### 2.1 Inyección de dependencias (SOLID: inversión de dependencias)
**Antes:** 31 campos `@Autowired private ...` en controladores y servicios. Las dependencias quedaban ocultas, los campos no podían ser `final` y las clases no se podían probar sin levantar Spring.
**Después:** inyección por constructor con campos `final`. Las pruebas unitarias (`InventarioServiceTest`, `ProductoServiceTest`, `UsuarioServiceTest`) crean los servicios con repositorios simulados.

### 2.2 Manejo de errores
**Antes:** `throw new RuntimeException("Stock insuficiente para: ...")` y bloques `catch (Exception e)` que convertían cualquier fallo en un mensaje o en un 500, lo que ocultaba la causa real.
**Después:**
- Excepciones con significado: `StockInsuficienteException`, `RecursoNoEncontradoException` y `DatoInvalidoException`.
- Un único `ApiExceptionHandler` las traduce a 422, 404 y 400 con un JSON uniforme.
- En la web, los controladores muestran el mensaje del error de negocio en la misma página, sin pantallas de error técnicas.

### 2.3 Responsabilidad única (SRP) y capas
**Antes:** los controladores calculaban totales, cambiaban stock y armaban reportes. El stock se podía editar desde el formulario del producto sin dejar rastro.
**Después:**
- Controladores delgados: reciben la petición, llaman al servicio y eligen la vista.
- Toda regla de stock está en `InventarioService`: el stock solo cambia con un movimiento (entrada, salida o ajuste), y cada movimiento queda en el kardex con motivo, referencia, usuario y fecha.
- `ProductoService` crea y edita productos, pero no toca el stock; el stock inicial entra como un movimiento "Compra".
- Web, API REST, escritorio y móvil usan las mismas reglas, porque todas pasan por los mismos servicios.

### 2.4 No repetirse (DRY)
- El menú lateral estaba copiado en 11 plantillas; ahora es un fragmento Thymeleaf (`fragments/sidebar`).
- Los estilos se unificaron en `tema.css` (web) y `estilos.css` (escritorio) con la misma paleta.
- Los motivos de movimiento están en un solo enum (`MotivoMovimiento`) que la web, la API, el escritorio y el móvil leen del servidor (`/api/v1/inventario/motivos`).

### 2.5 Nombres y legibilidad
- Nombres en español del dominio (kardex, entrada, salida, ajuste, motivo, referencia) usados igual en base de datos, código y pantallas.
- Métodos cortos con un propósito: `registrarMovimiento`, `guardarDesdeFormulario`, `cambiarEstado`.
- Comentarios de documentación solo donde explican el *porqué* (por ejemplo, por qué la API no usa sesión ni CSRF).
- Se retiraron comentarios de relleno del código original, como `// ← Agregar esta línea`.

### 2.6 Seguridad como parte de la calidad (ISO/IEC 27001 e ISO/IEC 25010, seguridad)
- **Borrados:** los borrados por GET permitían eliminar datos abriendo un enlace. Ahora son POST con protección CSRF, y los productos se desactivan en lugar de borrarse, para no perder el historial.
- **Contraseñas:** se cifran con BCrypt y no se vuelven a cifrar al editar el usuario (defecto D-05).
- **Roles:** solo ADMIN gestiona usuarios y desactiva productos; esto se verifica con pruebas (403 para el operador).
- **Datos del repositorio:** el script SQL ya no tiene correos personales reales (D-03).

### 2.7 Complejidad
`lizard` sobre las tres aplicaciones:
- Ninguna función supera CCN 10.
- La función más compleja del móvil (CCN 13, el `when` que elegía la pantalla) se partió en `PantallaSeccion`, y quedó en 8.

## 3. Deuda técnica pendiente

| Elemento | Impacto | Propuesta |
|---|---|---|
| El paquete Java sigue llamándose `com.systempos` | Bajo, solo de nombres | Renombrar a `com.almastock` en una versión futura |
| Cobertura del escritorio 8,6 % (solo se prueba el cliente API) | Medio | Agregar pruebas de interfaz con TestFX |
| El móvil no mide cobertura | Medio | Activar JaCoCo en Gradle |
| Las entidades usan `@Data` de Lombok | Bajo, `equals` y `hashCode` incluyen todos los campos | Cambiar a `@Getter` y `@Setter` con `equals` por id |

## 4. Conclusión

El código pasó de tener la lógica dispersa en los controladores y sin pruebas a una estructura por capas con reglas en un solo lugar, errores con significado y 73 pruebas automatizadas. Los indicadores de mantenibilidad de ISO/IEC 25010 mejoran en todos los criterios medidos, y la complejidad se mantiene por debajo del umbral recomendado.
