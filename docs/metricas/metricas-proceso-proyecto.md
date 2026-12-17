# Métricas de proyecto y de proceso – AlmaStock

Complementa el [reporte métrico de producto](metricas-producto.md). Corte: 17/12/2026.
Las cifras salen del historial de Git, del [registro de defectos](registro-defectos.md) y de los reportes de pruebas en [`../pruebas/`](../pruebas/README.md).

> Los campos marcados con **[COMPLETAR]** los diligencia el equipo (fechas de entrega, horas reales y nombres).

## 1. Métricas de proyecto (planeación y avance)

### 1.1 Alcance

| Indicador | Planeado | Logrado | Cumplimiento |
|---|---|---|---|
| Módulos funcionales (Inicio, Inventario, Movimientos, Alertas, Proveedores, Reportes, Usuarios) | 7 | 7 | 100 % |
| Plataformas (web, escritorio, móvil) | 3 | 3 | 100 % |
| Endpoints de la API REST (`/api/v1` y `/api/login`) | — | 21 | — |
| Diagramas UML | 6 | 6 | 100 % |
| Ejecutables entregados (`.jar` y `.apk`) | 2 | 2 | 100 % |

### 1.2 Cronograma (hitos)

| Hito | Fecha planeada | Fecha real | Evidencia (commit) |
|---|---|---|---|
| Análisis del código base y API de inventario | [COMPLETAR] | 16/12/2026 | `c4ed953` |
| Rediseño como sistema de inventario (AlmaStock) | [COMPLETAR] | 17/12/2026 | `06e81b4`, `601c035` |
| Aplicación de escritorio | [COMPLETAR] | 17/12/2026 | `42b60cb` |
| Aplicación móvil | [COMPLETAR] | 17/12/2026 | `24878fc` |
| Integración continua, cobertura y métricas | [COMPLETAR] | 17/12/2026 | `782c787` |
| Alcance final "solo inventario" en las 3 plataformas | [COMPLETAR] | 17/12/2026 | `77270f4`, `73d0469`, `b0e0eb6` |
| Documentación, UML y evidencias | [COMPLETAR] | 17/12/2026 | este commit |
| Entrega del documento y video | [COMPLETAR] | [COMPLETAR] | — |

### 1.3 Esfuerzo y equipo

| Integrante | Rol / componente | Horas estimadas | Horas reales | Commits |
|---|---|---|---|---|
| [COMPLETAR] | Web y API (backend) | [COMPLETAR] | [COMPLETAR] | [COMPLETAR] |
| [COMPLETAR] | Escritorio (JavaFX) | [COMPLETAR] | [COMPLETAR] | [COMPLETAR] |
| [COMPLETAR] | Móvil (Android) | [COMPLETAR] | [COMPLETAR] | [COMPLETAR] |
| [COMPLETAR] | Pruebas, métricas y documentación | [COMPLETAR] | [COMPLETAR] | [COMPLETAR] |

Para contar commits por integrante: `git shortlog -sn almastock`.

## 2. Métricas de proceso

### 2.1 Volumen de cambios (Git)

| Indicador | Valor |
|---|---|
| Commits sobre la base SystemPOS (`c48558e..almastock`), sin contar el de documentación | 18 |
| Archivos modificados | 203 |
| Líneas agregadas / eliminadas | +9 696 / −7 273 |
| Commits del código base original | 5 |

### 2.2 Defectos por fase de detección

| Fase | Defectos | IDs |
|---|---|---|
| Análisis del código base (revisión estática) | 7 | D-01, D-02, D-03, D-05, D-06, D-07, D-08 |
| Revisión de código limpio | 1 | D-10 |
| Pruebas de integración | 1 | D-09 |
| Pruebas de sistema (PC del equipo) | 1 | D-04 |
| Aceptación / producción | 0 | — |
| **Total** | **10** | |

| Severidad | Cantidad | Corregidos |
|---|---|---|
| Alta | 3 | 3 |
| Media | 5 | 5 |
| Baja | 2 | 2 |

Indicadores derivados:

- **Eficacia de eliminación de defectos (DRE)** = defectos antes de entrega / total = 10 / 10 = **100 %**.
- **Defectos corregidos con prueba automatizada** = 8 de 10 (**80 %**); D-02 y D-03 se verificaron por revisión manual.
- **Densidad de defectos** = 10 defectos / 3,17 KLOC (backend + escritorio + móvil) ≈ **3,2 defectos por KLOC**.
- **Tiempo medio de corrección**: todos los defectos se corrigieron el mismo día en que se registraron.

### 2.3 Pruebas

| Indicador | Línea base SystemPOS | AlmaStock |
|---|---|---|
| Casos de prueba automatizados | 1 (solo `contextLoads`, sin aserciones) | 73 |
| Casos fallidos en la última ejecución | — | 0 |
| Porcentaje de éxito | — | 100 % |
| Cobertura de líneas del backend | 0 % | 75,9 % |
| Pruebas por cada 100 líneas de código del backend | 0,1 | 5,4 |

### 2.4 Integración continua

El pipeline `.gitlab-ci.yml` tiene etapas de compilación, pruebas, cobertura y métricas para backend, escritorio y móvil, y publica como artefactos el `.jar`, el `.apk` y los reportes JUnit. Indicador sugerido para el seguimiento: porcentaje de pipelines exitosos en GitLab (CI/CD → Pipelines).

## 3. Relación con las normas

- **ISO 9001** (cláusulas 8 y 10): el registro de defectos documenta las no conformidades y sus acciones correctivas; los hitos y el control de versiones dan trazabilidad.
- **ISO/IEC/IEEE 29119**: casos de prueba, niveles y técnicas en [`../pruebas/README.md`](../pruebas/README.md).
- **ISO/IEC 25010**: las métricas de producto (complejidad, cobertura) miden mantenibilidad y fiabilidad.
