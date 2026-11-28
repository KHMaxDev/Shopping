# Estado del proyecto

Fase activa: **2 — Compras**, iniciada el 2026-11-28. La fase 1 dejó la siguiente base. Base implementada, APK generado, 9 pruebas aprobadas y Lint sin errores; validación física pendiente. Ver [implementación y validación](15-FASE-01.md). El avance de fase no cierra automáticamente los pendientes de corpus y cobertura externa de fase 0.

### Checklist de fase 1

- [x] Crear proyecto Android Studio con Kotlin DSL y wrapper.
- [x] Inicializar Git local y fijar dependencias mediante Version Catalog.
- [x] Implementar MVVM, StateFlow, repositorios e inyección Hilt.
- [x] Crear sistema de diseño y navegación de cinco secciones.
- [x] Implementar tutorial, perfil local y preferencias tipográficas persistentes.
- [x] Configurar Room v1, exportación de esquema y estrategia de migraciones sin pérdida de datos.
- [x] Compilar APK, ejecutar pruebas locales y Android Lint.
- [x] Preparar cuatro pruebas instrumentadas, AVD de teléfono y variante de medición de arranque; [registro del 2026-11-28](16-VALIDACION-DISPOSITIVO.md).
- [ ] Revisar en teléfono/emulador de teléfono: TalkBack, teclado, orientación y rendimiento.

## Estado de la fase 0

Actualización: 2026-11-27. Estado global: **en curso**, no cerrada.

| Tarea del plan | Estado | Evidencia / siguiente paso |
|---|---|---|
| Alcance y requerimientos definitivos | Línea base preparada; revisión pendiente | 01 y 02; confirmar ajustes antes de congelar alcance |
| Investigar precios PROFECO en Chetumal | Investigación inicial realizada; cobertura no verificada | 09; revisar filas del archivo oficial |
| Analizar APIs y condiciones | Matriz inicial preparada | 09; faltan validaciones de cobertura, cuotas y licencias específicas |
| Recolectar tickets diversos | Protocolo preparado; 0 tickets reales | research/TICKETS.md; aportar corpus autorizado |
| Criterios de aceptación | Definidos como propuesta | 12; calibrar OCR y rendimiento con evidencia |
| Diagramas y prototipos | Arquitectura, ER, flujos y seis wireframes preparados | 03, 05, 08 y prototypes; revisión con usuarios pendiente |

## Pendientes concretos para cerrar

1. Responsable de producto: revisar alcance y decisiones D01-D08; elegir nombre definitivo si se requiere antes del proyecto Android.
2. Investigación: verificar datos oficiales de Chetumal/localidad y Othón P. Blanco/municipio, fechas, productos y sucursales; registrar resultado aun si cobertura es insuficiente. El MVP sigue funcionando sin fuente externa.
3. Usuario/equipo de campo: reunir 50-100 tickets autorizados; primer lote recomendado de 10 de tres comercios para ajustar anotaciones. No se han solicitado ni enviado mensajes a terceros.
4. Equipo de pruebas: seleccionar dispositivo real de referencia y usuarios piloto. Ejecutar recorrido de prototipos y registrar problemas observados.

## Fases de implementación

1. **Base implementada:** fundamentos Android, Git, dependencias, navegación, tutorial, preferencias y Room; revisión física pendiente.
2. **En curso:** registro manual con sugerencias de comercios y productos usados, historial con edición y eliminación, y presupuestos semanal, quincenal y mensual. Revisión manual de la versión anterior aprobada por el usuario. Añadidos categorías de producto, tipo y sucursal de comercio, precios de compras por establecimiento y desglose del gasto por categoría y establecimiento con consulta anual.
3. Digitalización: captura, OCR, intérprete y revisión.
4. Listas y comparación: importación de listas, normalización y estimados; MVP local.
5. Inteligencia: integraciones autorizadas, recomendaciones y voz.
6. Validación: rendimiento, accesibilidad, usuarios y entrega.

Las 16 semanas del PDF son orientativas, no un compromiso de fechas. La fase 0 no incluye un APK ni la configuración inicial de Gradle.


