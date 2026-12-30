# Arquitectura propuesta

Un módulo Gradle `app`, Kotlin, MVVM y separación de responsabilidades. La UI observa StateFlow del ViewModel; los casos de uso aplicarán las reglas de compras; Room contiene los datos estructurados y DataStore preferencias. Dominio no depende de Android. En fase 1 se implementan ViewModel, interfaces de repositorio, persistencia de perfil/preferencias e inyección Hilt; no se introducen casos de uso triviales para delegar una única llamada.

```mermaid
flowchart TD
  UI[Compose / Material 3] --> VM[ViewModel / StateFlow]
  VM --> UC[Casos de uso del dominio]
  UC --> RI[Interfaces de repositorio]
  RI --> RE[Implementaciones de datos]
  RE --> DB[(Room / SQLite)]
  RE --> DS[DataStore]
  RE --> FS[Archivos privados]
  PHOTO[Cámara o selector de fotos] --> OCR[OCR local]
  OCR --> DRAFT[Borrador revisable]
  DRAFT --> UI
  EXT[Adaptadores externos futuros] -.-> RE
```

Organización actual (2026-12-30):

| Paquete | Contenido |
|---|---|
| `core/designsystem`, `core/speech` | Tema, componentes comunes (`Page`, `LazyPage`, campos) y dictado |
| `domain/shopping` | Reglas sin interfaz: importes, periodos, presupuestos, lector de tickets, listas y comparación |
| `domain/repository` | Interfaces `ShoppingRepository`, `ProfileRepository` y `SettingsRepository` |
| `data/local`, `data/repository` | Room, DataStore y las implementaciones |
| `feature/{purchases,scan,expenses,prices,lists,settings,onboarding}` | Pantallas y ViewModels por función |
| `navigation`, `di` | Rutas e inyección Hilt |

Las pantallas no acceden a los DAO. Las compras se leen una vez en `PurchasesViewModel`, compartido por formulario, precios, gastos y listas. Las escrituras corren en el ViewModel y avisan si se guardaron. Excepción aceptada: el dominio usa las entidades de Room (`Purchase`, `Budget`…) en lugar de duplicarlas.

La confirmación de una compra escribe cabecera, partidas y observaciones de precio en una transacción. Doble toque no duplica escrituras. La edición y eliminación invalidan las observaciones vinculadas y refrescan consultas reactivas. Las imágenes no se almacenan como BLOB: archivo privado con referencia; limpieza posterior a transacción y recuperación de huérfanos.

Las APIs futuras son adaptadores opcionales. Un fallo remoto no bloquea Room. Se conserva procedencia y licencia antes de mezclar datos externos con el historial personal.
