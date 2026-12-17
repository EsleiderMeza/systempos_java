# Diagramas UML – AlmaStock

Los diagramas están escritos en **Mermaid**, así GitLab y GitHub los dibujan directamente al abrir este archivo
(no hace falta instalar nada). Cada diagrama también está en su propio archivo `.mmd` dentro de esta carpeta.

| Diagrama | Qué muestra |
|---|---|
| [1. Casos de uso](#1-casos-de-uso) | Qué puede hacer cada tipo de usuario |
| [2. Clases del dominio](#2-clases-del-dominio) | Entidades, servicios y sus relaciones |
| [3. Componentes](#3-componentes) | Cómo se conectan web, escritorio, móvil, API y base de datos |
| [4. Secuencia: registrar una salida](#4-secuencia-registrar-una-salida-por-vencimiento) | Validaciones al sacar mercancía de la bodega |
| [5. Estados del producto](#5-estados-del-stock-de-un-producto) | OK, stock bajo, agotado, inactivo |
| [6. Despliegue](#6-despliegue) | Dónde corre cada pieza |

## 1. Casos de uso

```mermaid
flowchart LR
    Op(["👤 Operador de bodega"])
    Ad(["👤 Administrador"])
    Ad -. hereda de .-> Op

    subgraph S["AlmaStock (web, escritorio y móvil)"]
        UC1([Iniciar sesión])
        UC2([Consultar inventario e indicadores])
        UC3([Registrar entrada: compra, devolución de cliente])
        UC4([Registrar salida con motivo: venta, daño, vencimiento, uso interno, pérdida])
        UC5([Registrar ajuste: conteo físico, corrección])
        UC6([Consultar kardex de un producto])
        UC7([Ver alertas de stock bajo y agotados])
        UC8([Crear o editar producto])
        UC10([Gestionar proveedores])
        UC11([Generar reportes y exportar CSV])
        UC9([Desactivar o activar producto])
        UC12([Gestionar usuarios - solo web])
        UCV([Validar stock suficiente])
    end

    Op --- UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC8 & UC10 & UC11
    Ad --- UC9 & UC12
    UC4 -. include .-> UCV
    UC8 -. "extend: stock inicial" .-> UC3
```

## 2. Clases del dominio

```mermaid
classDiagram
    direction LR
    class Proveedor {
        -Long id
        -String nombre
        -String documento
        -String telefono
        -String direccion
        -String email
    }
    class Producto {
        -Long id
        -String codigo «único»
        -String nombre
        -BigDecimal precioCompra
        -BigDecimal precioVenta
        -Integer stock
        -Integer stockMinimo
        -Integer activo
    }
    class MovimientoInventario {
        -Long id
        -TipoMovimiento tipo
        -MotivoMovimiento categoria
        -Integer cantidad
        -Integer stockAnterior
        -Integer stockResultante
        -String motivo
        -String referencia
        -String usuario
        -LocalDateTime fecha
        +getMotivoEtiqueta() String
    }
    class TipoMovimiento {
        <<enumeration>>
        ENTRADA
        SALIDA
        AJUSTE
    }
    class MotivoMovimiento {
        <<enumeration>>
        COMPRA
        DEVOLUCION_CLIENTE
        VENTA
        DANO
        VENCIMIENTO
        DEVOLUCION_PROVEEDOR
        USO_INTERNO
        PERDIDA
        CONTEO_FISICO
        CORRECCION
        +delTipo(tipo) List
        +porDefecto(tipo) MotivoMovimiento
    }
    class Usuario {
        -Long id
        -String usuario «único»
        -String clave «BCrypt»
        -String rol «admin | operador»
        -Integer estado
    }
    class InventarioService {
        +registrarMovimiento(req, usuario) Producto
        +obtenerKardex(productoId) List
        +obtenerResumen() ResumenInventarioDTO
        ~calcularStockResultante(p, tipo, cant) int
    }
    class ProductoService {
        +guardarDesdeFormulario(datos, proveedorId, stockInicial, usuario) Producto
        +cambiarEstado(id, activo) Producto
    }
    class ReporteService {
        +generar(desde, hasta) ReporteInventarioDTO
        +exportarCsv(desde, hasta) String
    }

    Proveedor "0..1" --> "*" Producto : abastece
    Producto "1" --> "*" MovimientoInventario : kardex
    MovimientoInventario --> TipoMovimiento
    MovimientoInventario --> MotivoMovimiento
    MotivoMovimiento --> TipoMovimiento : pertenece a
    ProductoService ..> InventarioService : stock inicial como ENTRADA
    InventarioService ..> MovimientoInventario : crea
    InventarioService ..> Producto : actualiza stock
    ReporteService ..> MovimientoInventario : agrupa por motivo
```

## 3. Componentes

```mermaid
flowchart TB
    subgraph Clientes
        WEB["Navegador web<br/>Thymeleaf + CSS"]
        ESC["App de escritorio<br/>JavaFX 21 (.jar)"]
        MOV["App móvil<br/>Kotlin + Jetpack Compose (.apk)"]
    end
    subgraph Backend["Backend Spring Boot 3.2 · Java 17"]
        SEC["Spring Security<br/>formulario web + HTTP Basic"]
        CW["Controladores web<br/>/inventario /productos /proveedores /reportes /usuarios"]
        API["API REST v1<br/>/api/v1/..."]
        SRV["Servicios<br/>Inventario · Producto · Proveedor · Reporte · Usuario"]
        REP["Repositorios Spring Data JPA"]
    end
    DB[("MySQL 8<br/>H2 en pruebas y modo local")]

    WEB -- "HTTP con sesión" --> SEC
    ESC -- "HTTP Basic + JSON" --> SEC
    MOV -- "HTTP Basic + JSON" --> SEC
    SEC --> CW & API
    CW --> SRV
    API --> SRV
    SRV --> REP
    REP -- JDBC --> DB
```

## 4. Secuencia: registrar una salida por vencimiento

```mermaid
sequenceDiagram
    actor U as Operador
    participant C as App (web, escritorio o móvil)
    participant A as InventarioApiController
    participant S as InventarioService
    participant P as ProductoRepository
    participant M as MovimientoInventarioRepository

    U->>C: Producto, SALIDA, motivo "Vencimiento", cantidad 3, ref. ACTA-07
    C->>A: POST /api/v1/inventario/movimientos
    A->>S: registrarMovimiento(request, usuario)
    S->>S: resolverCategoria(SALIDA, VENCIMIENTO)
    alt el motivo no corresponde al tipo
        S-->>A: DatoInvalidoException
        A-->>C: 422 "El motivo no corresponde…"
    end
    S->>P: findById(productoId)
    P-->>S: Producto (stock 10)
    alt producto desactivado
        S-->>A: DatoInvalidoException
        A-->>C: 422 "El producto está inactivo"
    end
    S->>S: calcularStockResultante(10, SALIDA, 3)
    alt cantidad mayor al stock
        S-->>A: StockInsuficienteException
        A-->>C: 422 "Stock insuficiente"
    else stock suficiente
        S->>P: save(producto, stock 7)
        S->>M: save(movimiento 10 → 7, VENCIMIENTO, ACTA-07)
        S-->>A: Producto actualizado
        A-->>C: 201 Created {stock: 7}
        C-->>U: "Movimiento registrado. Stock actual: 7"
    end
```

## 5. Estados del stock de un producto

```mermaid
stateDiagram-v2
    [*] --> Agotado : se crea con stock 0
    [*] --> OK : se crea con stock inicial
    OK --> StockBajo : salida deja stock ≤ mínimo
    StockBajo --> Agotado : salida deja stock = 0
    Agotado --> StockBajo : entrada (stock ≤ mínimo)
    StockBajo --> OK : entrada (stock > mínimo)
    Agotado --> OK : entrada (stock > mínimo)
    OK --> Inactivo : se desactiva
    StockBajo --> Inactivo : se desactiva
    Agotado --> Inactivo : se desactiva
    Inactivo --> OK : se activa (conserva su kardex)
```

## 6. Despliegue

```mermaid
flowchart LR
    subgraph Servidor["Servidor · Docker Compose"]
        B["almastock-backend<br/>Java 17 · puerto 8081"]
        DB[("almastock-mysql<br/>MySQL 8 · puerto 3307")]
        B -- JDBC --> DB
    end
    subgraph PC["PC del usuario"]
        NAV["Navegador web"]
        DJ["AlmaStock-escritorio.jar"]
    end
    subgraph Cel["Celular Android 7+"]
        APK["AlmaStock.apk"]
    end
    subgraph CI["GitLab CI/CD"]
        PIPE[".gitlab-ci.yml<br/>pruebas · JaCoCo · build"]
    end
    NAV -- "HTTP :8081" --> B
    DJ -- "REST /api/v1" --> B
    APK -- "REST /api/v1 por Wi-Fi" --> B
    PIPE -. construye y prueba .-> B
```

## Imágenes para el documento

Las mismas figuras exportadas a PNG (con `mermaid-cli`) para pegarlas en el documento IEEE están en [`imagenes/`](imagenes/).
