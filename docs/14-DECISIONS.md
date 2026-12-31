# Registro de decisiones

Todas son decisiones de trabajo propuestas en fase 0 (2026-11-27), no aprobaciones atribuidas al usuario.

| ID | Decisión | Motivo / validación pendiente |
|---|---|---|
| D01 | MVP con todos los P1, P2/P3 posteriores | Mantener trazabilidad con el PDF; validar alcance con producto |
| D02 | Local sin backend ni cuenta | Utilidad sin internet ni costos externos |
| D03 | Un módulo, MVVM y capas simples | Evitar complejidad anticipada; verificar stack en fase 1 |
| D04 | MXN en centavos; decimales exactos | Evitar errores monetarios; HALF_UP por partida propuesto |
| D05 | OCR latino incluido y revisión obligatoria | Primer uso sin red; medir tamaño y precisión |
| D06 | Chetumal y nombre Mis compras provisionales | Cobertura, marca y usuarios piloto pendientes |
| D07 | Fuentes externas no bloquean MVP | PROFECO local no comprobado; permisos de otras fuentes por revisar |
| D08 | Respaldo y RF-21 posteriores | Conflicto de RNF-14 con alcance P1; resolver antes de distribución amplia |
| D09 | Sin tarjeta intermitente de listas | Legibilidad y accesibilidad; acción estática visible |
| D10 | Periodos calendario y etiquetas de antigüedad explícitas | Evitar ambigüedad; revisar con usuarios antes de implementación |

Pendientes adicionales: applicationId definitivo, dispositivo de referencia, política de retención de fotos, umbrales por categoría, dataset real, prueba de manuscritos y fechas del cronograma.

## Decisiones del 2026-12-30

- Los presupuestos se guardan por periodo con herencia hacia adelante, sin cambiar el esquema de Room: la clave pasa de `Mensual` a `Mensual/2026-12-01`. Elección de implementación, por confirmar por el responsable de producto.
- Tres ViewModels para compras, gastos y listas, creados en `MainActivity`; así no se añade la dependencia `hilt-navigation-compose`.
- La barra inferior se mantiene con cualquier tamaño de letra, con etiquetas de hasta el 130 %. Sustituye el menú de secciones de la fase 1, que quitaba los accesos a la vista a quien usa letra más grande.
- La compra se anota después de comprar, con ticket o a mano sobre la lista, y termina en un resumen. Diseño aprobado por el responsable del producto en `18-DISENO-LISTA-Y-COMPRA.md`.
- `PurchaseForm` sirve para anotar a mano, revisar un ticket y corregir una compra: las tres comparten validación, aviso de duplicado y guardado.
- Las categorías, tipos de comercio y claves de periodo siguen en el código porque se guardan como datos. Los demás textos de la interfaz están en `strings.xml`.

## Decisiones de implementación de fase 1

- Se inicia fase 1 por petición del usuario manteniendo los pendientes documentales de fase 0.
- Stack fijado en Version Catalog; Kotlin integrado en AGP 9.2.1, Gradle 9.4.1, JVM 17 y SDK 36. Ver `15-FASE-01.md` para fuentes y validación.
- Perfil local único con clave interna 1 en Room versión 1; UUID se reserva para entidades de negocio futuras. No crear tablas sin funcionalidad implementada.
- Nombre opcional máximo 80 caracteres. Fuente sistema/sans/serif y escala 100/125/150% combinada con accesibilidad Android. Con escala efectiva mayor a 150% se usaba un menú de secciones; sustituido el 2026-12-30.
- Sin migración ficticia inicial ni fallback destructivo. Cada futura evolución tendrá esquema y prueba de conservación.
