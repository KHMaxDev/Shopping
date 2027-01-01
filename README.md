# Mis compras

Aplicación Android para hacer la lista, anotar lo que pagaste y saber dónde te conviene comprar. Pensada para personas mayores: letra grande, botones amplios y una tarea por pantalla. Funciona sin cuenta, sin servidor y sin permiso de internet; los datos se quedan en el teléfono.

## Capturas

| Inicio | Mi lista | Anotar mi compra |
|:---:|:---:|:---:|
| <img src="docs/screenshots/app/inicio.png" width="240" alt="Inicio con la lista pendiente, el botón Anotar mi compra y lo que queda del presupuesto"> | <img src="docs/screenshots/app/lista.png" width="240" alt="Lista de la despensa con productos por marcar"> | <img src="docs/screenshots/app/registrar.png" width="240" alt="Elección entre escanear el ticket o escribir a mano"> |
| **Resumen de la compra** | **Precios** | **Gastos** |
| <img src="docs/screenshots/app/resumen.png" width="240" alt="Desglose de una compra con la tienda donde cada producto costó menos"> | <img src="docs/screenshots/app/precios.png" width="240" alt="Comparación del precio por litro y por kilo entre establecimientos"> | <img src="docs/screenshots/app/gastos.png" width="240" alt="Ingresos, gastos y desglose por categoría del mes"> |

Capturas del emulador `Compras_API36` con datos ficticios.

## Qué hace

- **Listas:** se escriben, se dictan o se importan de una foto. También sugiere productos que compras seguido.
- **Compras:** se anotan escaneando el ticket o a mano, sobre la propia lista. Nada se guarda sin que lo confirmes.
- **Resumen:** muestra el desglose, en qué otra tienda costó menos cada producto y cuánto queda del presupuesto.
- **Precios:** compara lo que has pagado por producto y establecimiento, por litro, kilo o pieza.
- **Gastos:** ingresos y gastos por día, semana, quincena, mes o año, con desglose por categoría o establecimiento, presupuestos y alertas.
- **Perfil:** nombre, tamaño y tipo de letra.

Las comparaciones usan solo los precios que has registrado; la aplicación no consulta ofertas de las tiendas.

## Estado

El recorrido de lista, compra y resumen está implementado. Faltan medir la precisión del OCR con tickets reales y probar en un teléfono físico y con TalkBack. El detalle está en [el estado del proyecto](docs/11-ROADMAP.md) y [el diseño de la lista a la compra](docs/18-DISENO-LISTA-Y-COMPRA.md), que incluye las partes pendientes: recomendaciones dentro de la lista, ahorro, recordatorios y ofertas.

## Ejecutar el proyecto

Requiere Android Studio y el SDK 36; la aplicación funciona desde Android 8.0 (API 26). Abre esta carpeta en Android Studio, configura el SDK en `local.properties` y usa el JDK de Android Studio.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest lintDebug
```

Para instalarla en un teléfono o emulador conectado:

```powershell
./gradlew.bat installDebug
```

Las pruebas instrumentadas se describen en [el registro de validación](docs/16-VALIDACION-DISPOSITIVO.md).

### Versión release

La variante release usa R8. Para firmarla, crea `keystore.properties` en la raíz con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Git ignora ese archivo y los `.jks`. Sin él, el APK release queda sin firma.

## Uso y datos

- **Dos tickets en una foto:** elige «Ticket izquierdo» o «Ticket derecho» en «Zona de la foto» antes de importarla. Cada selección genera una compra independiente.
- **Lectura del ticket:** el modelo latino de ML Kit va incluido en el APK. La foto que tomas desde la aplicación se borra tras leerla (las importadas siguen en tu galería) y solo se conserva su huella, para avisar de duplicados.
- **Dictado:** se hace en el teléfono cuando es posible. Si eliges el servicio de voz del teléfono, ese servicio aplica sus propias condiciones.
- **Presupuestos:** los de semana, quincena, mes y año se aplican desde el periodo en que se configuran; los anteriores conservan el suyo. El límite diario vale solo para su fecha.
- **Respaldo:** no hay. Al desinstalar la aplicación se pierden los datos.
- **Actualizaciones:** la base de datos Room está en la versión 6 y `MigrationTest` comprueba que las migraciones desde las versiones anteriores conservan los datos.

## Tecnología

Kotlin, Jetpack Compose, Room, DataStore, Hilt y ML Kit, en un solo módulo Gradle. La guía para contribuir, también para agentes de código, está en [AGENTS.md](AGENTS.md).

## Documentación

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
- [Auditoría técnica y su seguimiento](docs/17-AUDITORIA.md).
- [Protocolo de recolección de tickets](docs/research/TICKETS.md).
- [Diseño de la lista a la compra](docs/18-DISENO-LISTA-Y-COMPRA.md).

Los prototipos y escenarios de la fase 0 son antecedentes con ejemplos simulados, no evidencia de funciones implementadas.
