# Documentación técnica – AlmaStock

| Carpeta | Contenido | Capítulo del documento |
|---|---|---|
| [`uml/`](uml/README.md) | 6 diagramas UML en Mermaid: casos de uso, clases, componentes, secuencia de una salida, estados del producto y despliegue | 2.1 |
| [`calidad/`](calidad/informe-codigo-limpio.md) | Informe de código limpio: comparación del código original con el actual | 2.2 |
| [`pruebas/`](pruebas/README.md) | Plan y casos de prueba (ISO 29119), reportes JUnit, cobertura JaCoCo y capturas de web y escritorio | 2.3, 2.4 |
| [`metricas/`](metricas/) | [Métricas de producto](metricas/metricas-producto.md), [de proceso y proyecto](metricas/metricas-proceso-proyecto.md) y [registro de defectos](metricas/registro-defectos.md) | 2.4 |

Los diagramas Mermaid se ven como imagen directamente en GitLab y GitHub.
Las métricas de producto se regeneran con `python3 scripts/metricas.py` después de `./mvnw verify` en `backend/` y `escritorio/`.
