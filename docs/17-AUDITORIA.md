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

## Seguimiento — 2026-12-30

| # | Estado | Resultado |
|---|---|---|
| 1 | Hecho en local, falta subir | **Corrección:** el hallazgo original estaba equivocado. Sí había remoto (`KHMaxDev/Shopping`) y el trabajo de las fases 3 a 5 ya estaba allí desde el 25 de diciembre; faltaba en el historial local. Los historiales quedaron unidos. El repositorio es público: decidir si debe ser privado antes de `git push`. |
| 2 | Hecho | Lee miles en total, partidas y campos escritos. |
| 3 | Hecho | Las migraciones v1 a v5 → v6 conservan los datos. |
| 4 | Hecho | Presupuesto por periodo; ver la regla en 06. |
| 5 | Hecho | El borrador solo se limpia si se guardó. |
| 6 | Hecho | La foto se borra al salir y se limpian las abandonadas. |
| 7 | Hecho | Repositorio, tres ViewModels y una carpeta por función. |
| 8 | Hecho | Textos en `strings.xml`, salvo valores que se guardan como datos. |
| 9 | Hecho en Precios y Gastos | Ver la medición. Sin consultas por periodo: leer 1,000 compras tardó menos de 160 ms. |
| 10 | Configurado, sin compilar | R8 y firma opcional. Falta generar y probar la variante. |
| 11 | Hecho | README, 03, 06, 11, 13, 14 y 16. |

**Medición con 1,000 compras y 10,000 partidas** (simulador en PC, sirve para comparar, no representa un teléfono):

| Pantalla | Antes | Después |
|---|---|---|
| Precios, elementos dibujados | 25,005 | 17 |
| Precios, abrir | 3.8 s | 0.4 s |
| Precios, escribir en el buscador | 2.1 s | 0.3 s |
| Gastos, vista anual | 2.0 s | 0.4 s |

**Verificación:** 48 pruebas locales aprobadas, 17 nuevas. Se compilaron con las mismas versiones de librerías, pero fuera de Gradle. Falta ejecutar Gradle, Lint, la variante con R8 y las pruebas en emulador.
