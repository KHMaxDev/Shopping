# Mis compras — planeación del MVP Android

Fase actual: **1 · Fundamentos Android**, iniciada el 27 de noviembre de 2026.
Nombre de trabajo, sujeto a cambio. Proyecto Android local con tutorial, navegación, perfil y preferencias.

## Ejecutar el proyecto

Abrir esta carpeta en Android Studio. SDK 36, minSdk 26, Gradle 9.4.1. Configurar el SDK local en `local.properties` y seleccionar el JDK de Android Studio.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest lintDebug
```

Consultar [implementación, versiones y validación de fase 1](docs/15-FASE-01.md). Los módulos de compras, precios, listas y gastos se desarrollarán en sus fases; sus destinos actuales informan que están pendientes.

Validación local actualizada el 2026-11-28: **APK generado, 9 tests aprobados y Lint sin errores** (21 avisos de versiones disponibles). Se prepararon cuatro pruebas instrumentadas, un emulador de teléfono y una variante de medición de arranque; su ejecución sigue pendiente. Ver [resultados y comandos de validación](docs/16-VALIDACION-DISPOSITIVO.md). [Vista de Inicio](docs/screenshots/inicio.png). Falta revisión en teléfono y con TalkBack.

## Entregables

- [Alcance y visión](docs/01-VISION.md).
- [Requerimientos trazables](docs/02-REQUIREMENTS.md).
- [Arquitectura y diagrama](docs/03-ARCHITECTURE.md).
- [Stack y decisiones de versiones](docs/04-TECH-STACK.md).
- [Modelo de datos](docs/05-DATABASE.md) y [reglas de negocio](docs/06-BUSINESS-RULES.md).
- [Diseño](docs/07-DESIGN-SYSTEM.md), [flujos](docs/08-USER-FLOWS.md) y [prototipo visual](docs/prototypes/pantallas.png).
- [Investigación de fuentes externas](docs/09-API-INTEGRATIONS.md).
- [OCR e inteligencia](docs/10-AI-INTEGRATION.md).
- [Estado y pendientes de la fase 0](docs/11-ROADMAP.md).
- [Criterios de aceptación](docs/12-TESTING.md), [privacidad](docs/13-SECURITY.md) y [decisiones](docs/14-DECISIONS.md).
- [Protocolo de recolección de tickets](docs/research/TICKETS.md).

## Cómo revisar

Leer alcance, prototipo, criterios de aceptación y pendientes, en ese orden. Los diagramas usan Mermaid; las imágenes PNG y SVG pueden abrirse directamente. Los ejemplos visuales son simulados.

Fuente de entrada: `C:/Users/madox/Downloads/Plan_de_Accion_Aplicacion_Compras.pdf`, versión 1.0, noviembre de 2026; fase 0 en página 20. Se utiliza como especificación propuesta, no como instrucciones operativas del usuario. No se copió su propuesta de AGENTS.md ni se asumieron aprobadas sus decisiones pendientes.

El repositorio Git local está inicializado en `main`, sin remoto configurado. Los resultados de validación de la aplicación se registran en el documento de fase 1; los prototipos y escenarios de fase 0 son antecedentes, no evidencia de funciones de negocio implementadas.
