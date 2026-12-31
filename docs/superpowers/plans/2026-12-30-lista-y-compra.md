# Plan: de la lista a la compra explicada

> Se ejecuta en la sesión principal, tarea por tarea, con prueba antes del código cuando hay comportamiento.

**Objetivo:** construir la parte 1 de [18-DISENO-LISTA-Y-COMPRA.md](../../18-DISENO-LISTA-Y-COMPRA.md).

**Arquitectura:** las reglas nuevas son funciones puras en `domain/shopping`. La compra y las marcas de la lista se guardan en una transacción de `ShoppingDao`. La interfaz usa botones y campos comunes de `core/designsystem`, y el resumen es una pantalla propia que se abre al guardar y desde Gastos.

**Tecnología:** la actual; no se añade ninguna dependencia ni cambia el esquema de Room (versión 6).

## Límites

- Dinero en centavos `Long`; la suma de productos es igual al total.
- `today()`, nunca `LocalDate.now()`.
- Textos en `strings.xml`; código en inglés.
- Texto principal 18 sp, secundario mínimo 16 sp, importe destacado 32 sp, botones y filas mínimo 56 dp.
- Ventana de comparación: 90 días. Las sugerencias por tienda de la lista siguen en 7 días hasta la parte 2.
- Sin commits hasta que el responsable los pida.

## Casos que hay que vigilar

1. Dos productos del ticket parecidos al mismo de la lista: solo uno se relaciona (tarea 1).
2. Ticket sin fecha o sin tienda: se pide el dato, no se supone (tarea 4).
3. Artículo gratuito a $0.00 en otra tienda: no se ofrece como precio más barato (tarea 1).
4. «Otros productos» repetido en varias compras: no se compara ni se sugiere (tarea 1).
5. Lista ya marcada por completo al anotar: sus productos siguen disponibles para poner precio (tarea 4).

## Tareas

### 1. Reglas de dominio

Archivos: crear `ProductNames.kt`, `TicketMatching.kt`, `PurchaseReview.kt`; modificar `Lists.kt`, `StoreComparison.kt`, `Reports.kt`, `Money.kt`. Prueba: `PurchaseReviewTest.kt`.

- [x] `productKey(name: String): String` sin mayúsculas, acentos, espacios repetidos ni espacio entre número y unidad; conserva la ñ. `isOtherProducts(name)`.
- [x] `linkToList(products: List<TicketProduct>, entries: List<ListEntry>): List<ListLink?>`, uno a uno; `confirmed` si el nombre es igual o la persona aceptó. Presentaciones distintas nunca se proponen.
- [x] `reviewPrices(receipt: Receipt, receipts: List<Receipt>): List<LinePrice>` con 90 días, último precio por sucursal y diferencia por cantidad.
- [x] `budgetStatus(budgets, receipts, movements, date): BudgetStatus?`, orden mensual, quincenal, semanal, anual, diario.
- [x] `currentList(lists, entries): PendingList?` y `dayText(date, today): String`.

### 2. Guardar compra y lista juntas

Archivos: `ShoppingDao.kt`, `ShoppingRepository.kt`, `LocalRepositories`, `PurchasesViewModel.kt`, `ListsViewModel.kt`. Prueba: `LocalPersistenceTest`.

- [x] `saveAndMark(value, lines, bought: List<String>)` en transacción; si la compra no es válida, la lista no cambia.
- [x] `allEntries: Flow<List<ListEntry>>`.

### 3. Estilo común y barra

Archivos: `Theme.kt`, `Components.kt`, `Inputs.kt`, crear `Buttons.kt`, `ComprasApp.kt`, `SpeechInput.kt`.

- [x] `PrimaryButton`, `SecondaryButton`, `DangerButton`, `BackButton`, `FormPage(bottom)`, `Field(error, amount)`, `DayPicker`.
- [x] Barra inferior siempre visible; prueba con letra al 300 %.

### 4. Inicio, lista y anotar compra

Archivos: crear `feature/home/HomeScreen.kt`, `feature/purchases/{RecordPurchase,PurchaseDraft,ProductEditor}.kt`; modificar `ShoppingLists.kt`, `PurchaseForm.kt`, `ScanTicket.kt`.

- [x] Pruebas de interfaz: compra a mano desde la lista marca los productos; ticket que no cuadra no se guarda y ofrece las tres salidas; «Sí» relaciona con la lista; ticket sin fecha exige elegirla.

### 5. Resumen y Gastos

Archivos: crear `PurchaseSummary.kt`; modificar `ExpensesScreen.kt`, `ExpenseReport.kt`, `PriceHistory.kt`, `ProfileScreen.kt`, `TutorialScreen.kt`.

- [x] Prueba: tras guardar se ve el precio menor de otra tienda, la diferencia y el presupuesto; sin otros precios se dice así.
- [x] Eliminar compra vive en el resumen, separado y con confirmación.

### 6. Verificación y documentación

- [x] `testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest`.
- [x] Capturas de cada pantalla nueva a tamaño normal y muy grande.
- [x] Actualizar las pruebas de dispositivo y los documentos que enumera el diseño.
