# Validación de pendientes de fase 1

Actualización: 2026-12-30. `validation-device/instrumentation.txt` registra siete pruebas instrumentadas aprobadas en el emulador, anteriores a la reorganización del 2026-12-30: hay que repetirlas. Siguen pendientes TalkBack, arranque y teléfono físico. Lo que sigue es el registro del 2026-11-28.

## Análisis de la infraestructura

La aplicación es 100% Compose, con Hilt, Room y DataStore. Hay nueve tests locales JUnit4: dos de ViewModel, tres de persistencia con Robolectric y cuatro de comportamiento de interfaz. Usan repositorios falsos donde conviene aislar la lógica y repositorios reales para persistencia. Las imágenes existentes se renderizan con Canvas nativo en Robolectric; no son una regresión visual por comparación de píxeles ni capturas de dispositivo.

Se añade un runner Hilt instrumentado y cuatro pruebas en `androidTest`, con módulos reales: teclado/rotación/recreación, tipografía/tutorial, SQLite del dispositivo y comprobaciones automáticas de accesibilidad. No se introducen mocks ni se reemplazan las pruebas locales. JaCoCo 0.8.14 queda configurado para la JVM 25 disponible, sin anunciar un porcentaje de cobertura que todavía no se haya medido.

## Entorno

No se encontró ningún teléfono conectado. Las imágenes preexistentes eran Wear OS. Se instaló Android 16/API 36 Google APIs x86_64 revisión 7 y se creó el AVD dedicado `Compras_API36`, perfil Pixel 5, 1080 × 2340, densidad 440, RAM 2 GB y cuatro núcleos. WHPX está disponible. El emulador Wear OS existente no se modificó.

El primer lanzamiento en segundo plano no permaneció activo y ADB informó `device offline`. La solicitud posterior para mantener el emulador en ejecución fue rechazada. No se ejecutaron los cuatro tests instrumentados ni la medición de arranque; tampoco se verificó TalkBack. No hay evidencia para dar esos pendientes por cerrados.

## Resultados comprobados

| Verificación | Resultado del 2026-11-28 |
|---|---|
| `assembleDebug assembleDebugAndroidTest` | APK de aplicación y APK de pruebas generados |
| `assembleDebugAndroidTest assembleBenchmark testDebugUnitTest` | BUILD SUCCESSFUL; cuatro tests instrumentados compilados; variante benchmark generada |
| Tests locales | 9/9 aprobados: ViewModel 2, persistencia 3, navegación 4 |
| `lintDebug` | BUILD SUCCESSFUL; 0 errores y 21 avisos de versiones disponibles |
| Teclado, rotación, SQLite y accesibilidad automática en Android | Preparados, sin ejecutar |
| Arranque, TalkBack y dispositivo físico | Pendientes |

El aviso adicional de Lint frente a la ejecución anterior corresponde a la nueva dependencia `hilt-android-testing`. No se ocultaron advertencias ni se cambió el SDK para eludirlas.

Las pruebas de teclado, rotación y servicios de accesibilidad deben distinguirse de las comprobaciones de semántica de Compose. TalkBack solo se dará por probado si está disponible y se verifica su interacción; las comprobaciones automáticas no sustituyen una revisión auditiva con usuarios.

## Comandos

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
./gradlew.bat assembleDebug assembleDebugAndroidTest
# Iniciar Compras_API36 en el puerto 5556 y esperar a que Android termine de arrancar.
./scripts/validate-device.ps1
./gradlew.bat testDebugUnitTest lintDebug
./gradlew.bat assembleBenchmark
./scripts/measure-startup.ps1
```

La variante `benchmark` usa la configuración release (no depurable), firma de desarrollo y paquete separado `com.app.compras.benchmark`. Sirve para mediciones locales, no para publicación. Las mediciones en emulador no acreditan el objetivo de rendimiento en un teléfono de gama media, y esta base aún no contiene compras ni el conjunto de 1,000 compras del plan.

Los scripts requieren el AVD `Compras_API36` y rechazan dispositivos físicos. `validate-device.ps1` instala los APK debug y de pruebas, activa el teclado virtual y exige cuatro pruebas aprobadas. Para medir arranque se instala primero `app/build/outputs/apk/benchmark/app-benchmark.apk`; el script guarda 30 muestras y sus estadísticas en `validation-device/startup.json`.

## Fuentes de método

- [Android: tests desde consola](https://developer.android.com/studio/test/command-line).
- [Android: emulador desde consola](https://developer.android.com/studio/run/emulator-commandline).
- [Android: pruebas de accesibilidad y TalkBack](https://developer.android.com/guide/topics/ui/accessibility/testing).
- [JaCoCo: soporte Java 25](https://www.jacoco.org/jacoco/trunk/doc/changes.html).
