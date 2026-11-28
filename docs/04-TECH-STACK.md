# Stack del proyecto

La base implementada y las versiones fijadas se describen en [fase 1](15-FASE-01.md) y `gradle/libs.versions.toml`. El resto de este documento conserva la distribución por fases del plan inicial.

| Área | Elección de trabajo | Momento |
|---|---|---|
| Plataforma | Android, Kotlin, Kotlin DSL, un módulo app | Fase 1 |
| Interfaz | Jetpack Compose, Material 3, Navigation Compose | Fase 1 |
| Estado | ViewModel, Coroutines, StateFlow | Fase 1 |
| Persistencia | Room, SQLite, DataStore | Fase 1 |
| Inyección | Hilt | Fase 1, comprobar compatibilidad |
| Captura | CameraX y selector de fotos del sistema | Fase 3 |
| OCR | ML Kit Text Recognition, modelo latino incluido | Fase 3 |
| Pruebas | JUnit, Room y Compose UI Testing | Según funcionalidad |
| Futuro | Retrofit/OkHttp, Serialization, WorkManager | Solo al necesitar integración |

API mínima 26 como propuesta del PDF. No se fijan números de AGP, Gradle, Kotlin, Compose, Hilt, Room, compileSdk o targetSdk sin revisar juntos Android Studio/JDK/SDK disponibles y documentación oficial en fase 1. Usar Version Catalog y versiones explícitas compatibles, nunca `+`.

El modelo OCR incluido favorece el primer uso sin red a costa de tamaño. La documentación oficial distingue instalación incluida y descargable: [ML Kit Android](https://developers.google.com/ml-kit/vision/text-recognition/v2/android), consultada 2026-11-27. Verificar requisitos de la versión elegida antes de incorporarla.

El objetivo de descarga menor a 50 MB se medirá; no se supone cumplido. Vico, voz y backend no son dependencias iniciales.
