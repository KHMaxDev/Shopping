# Auditoría técnica — 2026-12-30

## Resumen
La base funciona y el alcance está bien documentado. Antes de seguir construyendo hay que asegurar el trabajo en Git y corregir la lectura de importes con coma de miles.

**Cómo se revisó:** lectura del código principal (`app/src/main`), documentos y resultados guardados. No se compiló ni se ejecutaron pruebas hoy.

| Verificado en resultados guardados | Valor |
|---|---|
| Pruebas locales (8 de diciembre) | 31, sin fallos |
| Lint | 0 errores, 20 avisos |
| Instrumentadas (`docs/validation-device/instrumentation.txt`) | 7 aprobadas |
| Internet en el manifiesto final | Sin permiso `INTERNET` |

## Hallazgos por prioridad

| # | Prioridad | Hallazgo | Qué hacer | Esfuerzo |
|---|---|---|---|---|
| 1 | Crítica | Solo hay 2 commits (hasta "Phase 02") y no hay remoto. El trabajo posterior está sin commit, incluidos los esquemas Room 5 y 6. Un fallo del disco lo perdería. | Commit y remoto privado. Antes, agregar `.codex-attachments/` a `.gitignore` (tiene fotos y hoy entraría con `git add .`). | Bajo |
| 2 | Alta | `TicketParser.kt` no reconoce `1,234.50`: ni el total ni la partida. `amount()` tampoco acepta ese formato al escribirlo. | Aceptar separador de miles y agregar pruebas. | Bajo |
| 3 | Alta | No encontré pruebas de migración de Room (v1 a v6), aunque el README afirma que los datos se conservan. | `MigrationTestHelper` con los esquemas exportados. | Medio |
| 4 | Alta | Los presupuestos semanal, quincenal, mensual y anual se guardan sin fecha (clave `"Semanal"`, etc.). Cambiar el actual cambia también los periodos pasados. El diario sí tiene fecha. | Decidir la regla; si es por periodo, incluir la fecha de inicio en la clave. | Medio |
| 5 | Media | En Listas, las escrituras no manejan errores y el borrador se borra antes de confirmar que se guardó. | `try/catch` y limpiar solo al terminar bien. | Bajo |
| 6 | Media | Si se sale de la pantalla mientras se lee un ticket, la foto de cámara puede quedar en caché. | Borrar en un bloque `finally` o al iniciar. | Bajo |
| 7 | Media | La interfaz accede directo al DAO (`MainActivity` lo inyecta); solo ajustes usa ViewModel y repositorio. Las pantallas viven en `navigation/`. Contradice MVVM. | ViewModel y repositorio por función, una pantalla a la vez. | Alto |
| 8 | Media | Textos escritos en el código en lugar de `strings.xml` (RNF-15). | Migrar junto con el punto 7. | Medio |
| 9 | Media | Se cargan todas las compras en cada pantalla y se dibujan sin lista perezosa. No se ha medido con 1,000 compras. | Medir; luego `LazyColumn` y consultas por periodo. | Medio |
| 10 | Baja | El build release no activa R8 ni tiene firma propia. El tamaño final actual no está medido (el APK benchmark es del 28 de noviembre). | Configurar antes de distribuir. | Medio |
| 11 | Baja | Documentos desfasados: README dice fase 3 y Room v5; el código va en v6. Seguridad dice que el micrófono está pospuesto, pero se usa. La validación dice instrumentadas pendientes. | Actualizar README, 13 y 16. | Bajo |

## Pendientes del plan que siguen abiertos
- 0 tickets reales: la precisión del OCR no está medida.
- Sin validación en teléfono físico, TalkBack ni rendimiento.

## Orden sugerido
1. Puntos 1 y 2.
2. Puntos 3 a 6 y 11.
3. Reunir los primeros 10 tickets reales.
4. Puntos 7 a 10, junto con las funciones nuevas.

## Skills instaladas
Copiadas en `.claude/skills/` y `.agents/skills/` desde `github.com/android/skills` (commit `c3391a1`, Apache 2.0): testing-setup, jetpack-compose-performance, adaptive, edge-to-edge, r8-analyzer, bitmap-memory-analyzer, android-permissions-security, android-intent-security, play-policy-insights.

No se ejecutó ninguno de sus scripts. `r8-analyzer` pide instalar `protobuf` y `play-policy-insights` incluye un script que consulta Play Store.
