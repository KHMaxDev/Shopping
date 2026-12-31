# AGENTS.md

Guía para agentes de código que trabajan en este repositorio. `CLAUDE.md` importa este archivo: las reglas comunes se editan aquí.

## Proyecto

«Mis compras»: aplicación Android local (Kotlin, Jetpack Compose, Room, Hilt) para registrar compras y gastos en MXN, escanear tickets con OCR, hacer listas y comparar precios. No tiene backend, cuenta ni acceso a internet. Un solo módulo Gradle, `:app`, paquete `com.app.compras`.

Remoto: `https://github.com/KHMaxDev/Shopping`, rama principal `main`. Es **público**: todo lo que se suba queda a la vista.

## Comandos

PowerShell, desde la raíz. Requiere el SDK de Android en `local.properties`.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest lintDebug

# Una clase o una sola prueba
./gradlew.bat testDebugUnitTest --tests "com.app.compras.TicketParserTest"
./gradlew.bat testDebugUnitTest --tests "com.app.compras.MigrationTest.profileFromVersion1Survives"
```

Pruebas instrumentadas, solo en el emulador `Compras_API36` (puerto 5556):

```powershell
./gradlew.bat assembleDebug assembleDebugAndroidTest
./scripts/validate-device.ps1
```

El script exige exactamente 7 pruebas aprobadas; si añades o quitas pruebas en `androidTest`, actualiza ese número. También sobrescribe `docs/validation-device/instrumentation.txt`.

`assembleRelease` usa R8 y solo firma si existe `keystore.properties`. La variante `benchmark` es release con firma de desarrollo, para `scripts/measure-startup.ps1`.

## Arquitectura

```
Compose (feature/*) → ViewModel → ShoppingRepository / ProfileRepository / SettingsRepository → Room / DataStore
                 ↘ domain/shopping (funciones puras: periodos, presupuestos, OCR a borrador, listas, comparación)
```

- **ViewModels:** `MainActivity` crea los cuatro y los pasa a `ComprasApp`. No se usa `hiltViewModel()`; evitar la dependencia `hilt-navigation-compose` fue deliberado.
- **`PurchasesViewModel` es compartido:** lee todas las compras una vez y alimenta formulario, precios, gastos y listas. No abras otra lectura de compras por pantalla.
- **Escrituras:** pasan por `ViewModel.write(result) { … }` (`feature/WriteResult.kt`), que informa si se guardó. La pantalla solo limpia el borrador o navega cuando recibe `true`.
- **Las pantallas no acceden a los DAO.** El dominio sí usa las entidades de Room (`Purchase`, `Receipt`, `Budget`…); es una excepción aceptada, no las dupliques.
- **Navegación:** todas las rutas están en `navigation/ComprasApp.kt`. La barra inferior se ve siempre; sus etiquetas dejan de crecer al 130 %.
- **Entidades, `amount()` y `subtotal()`** están en `data/local/ShoppingDao.kt`.

## Reglas que no se deben romper

**Dinero y fechas**
- Importes en centavos (`Long`); cantidades como `String` decimal. Nunca `Float` ni `Double`. Usa `amount()`, `subtotal()` (HALF_UP) y `money()`.
- `1,234.50` es separador de miles; `12,50` es coma decimal.
- La suma de partidas debe coincidir al centavo con el total; `ShoppingDao.save` lo exige. Una compra sin partidas es válida. No corrijas diferencias del OCR en silencio.
- Usa `today()` (zona `America/Cancun`), no `LocalDate.now()`. Los periodos son `[inicio, fin)`.

**Presupuestos**
- La clave es `Periodo/fecha-de-inicio` (`Mensual/2026-12-01`) y rige hasta que otra posterior la cambie; `Diario` vale solo para su fecha. Las claves sin fecha son de versiones anteriores y siguen siendo válidas. Usa `budgetFor` y `budgetChanges`.

**Comportamiento**
- El OCR y el dictado producen borradores: nada se guarda sin confirmación del usuario.
- Marcar un artículo como comprado no crea un gasto. Guardar una compra sí marca los artículos relacionados, con `saveAndMark`.
- Un precio desconocido se muestra como faltante, nunca como cero.

**Privacidad**
- El manifiesto elimina el permiso `INTERNET` a propósito. No lo añadas ni incorpores servicios remotos sin acordarlo.
- La foto del ticket se borra tras leerla; solo se conserva su huella SHA-256. No registres en logs texto de tickets.
- No subas a Git tickets reales, `data/private/`, `.codex-attachments/`, `keystore.properties` ni llaves.

## Cambios en Room

La versión actual es la 6, con `AutoMigration` consecutivas. Para cambiar el esquema:

1. Sube `version` y añade la migración en `ComprasDatabase.kt`. Las columnas nuevas no nulas necesitan `@ColumnInfo(defaultValue = …)`.
2. Compila para generar `app/schemas/.../N.json` e inclúyelo en Git. No edites esos JSON a mano.
3. Amplía `MigrationTest`: añade el caso de la versión anterior y actualiza el rango `1..6`.

Nunca uses `fallbackToDestructiveMigration`.

## Convenciones

- Interfaz, documentación y mensajes de commit en español; identificadores, nombres de pruebas y comentarios del código en inglés.
- Los textos visibles van en `res/values/strings.xml`. Excepción: categorías, tipos de comercio y nombres de periodo (`Sin clasificar`, `Mensual`…) se guardan como datos; renombrarlos exige migrar lo ya guardado.
- Usa `LazyPage` si el contenido crece con los registros, `Page` si es fijo y `FormPage` si es un formulario (`core/designsystem/Components.kt`). Los botones y campos comunes están en `Buttons.kt` e `Inputs.kt`: una sola `PrimaryButton` por pantalla.
- Para comparar nombres de productos usa `productKey`, no `lowercase()`.
- Las versiones de dependencias van en `gradle/libs.versions.toml`. AGP 9 integra Kotlin: no añadas el plugin `kotlin-android`.
- Las pruebas locales con Android usan Robolectric con `@Config(sdk = [35], application = Application::class)`. `TestModels` crea los ViewModels reales sobre el repositorio que elija la prueba.

## Documentación

Consulta en `docs/` lo que afecte a tu cambio: `06-BUSINESS-RULES.md` (reglas), `03-ARCHITECTURE.md`, `14-DECISIONS.md` (decisiones y su motivo), `13-SECURITY.md` y `17-AUDITORIA.md` (pendientes técnicos). Actualízalos si el cambio los contradice.

- `05-DATABASE.md` es el modelo conceptual de la fase 0, no el esquema real; para este, mira `ShoppingDao.kt`.
- `app/schemas/README.md` describe la fase 1; de ahí solo sigue vigente la política de migraciones.
- No declares como hecho lo que no se ha comprobado. Siguen pendientes la precisión del OCR con tickets reales, el teléfono físico y TalkBack.

## Skills

Hay skills oficiales de Android y dos de la comunidad en `.agents/skills/`, con una copia idéntica en `.claude/skills/`. Son de terceros: no las edites y, si las actualizas, cambia ambas copias.

El estilo buscado es sencillo y pensado para adultos mayores. Para diseñarlo:

- `material-3` ([hamen/material-3-skill](https://github.com/hamen/material-3-skill), `2c26c7f`, MIT): componentes y tema en Compose. Asume `material3` 1.5.0; el proyecto usa el BOM `2025.08.01`, así que comprueba que la API exista antes de usarla.
- `age-friendly-ui` ([FeiFeiSeal/age-friendly-ui](https://github.com/FeiFeiSeal/age-friendly-ui), `650f7e4`, MIT y avisos W3C): revisión para personas mayores. Está en chino y pensada para web; aplica sus criterios, no su CSS. Responde en español.

Si una skill contradice este archivo (color dinámico, fuentes remotas, cambios de navegación), manda este archivo.
