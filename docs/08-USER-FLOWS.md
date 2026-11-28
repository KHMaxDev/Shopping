# Flujos y prototipos

```mermaid
flowchart TD
  A[Primera apertura] --> B[Tutorial: continuar u omitir]
  B --> C[Inicio]
  C --> D[Compra manual]
  C --> E[Cámara o foto]
  E --> F[OCR local y borrador]
  F --> G[Revisar fecha, tienda, partidas y total]
  D --> G
  G --> H{Datos consistentes?}
  H -- No --> G
  H -- Sí --> I{Posible duplicado?}
  I -- Sí --> J[Cancelar o confirmar compra distinta]
  J --> K[Guardar transacción]
  I -- No --> K
  K --> L[Historial y gastos actualizados]
```

```mermaid
flowchart LR
  A[Listas] --> B[Crear manual o desde foto]
  B --> C[Revisar nombres y cantidades]
  C --> D[Guardar lista]
  D --> E[Marcar productos]
  D --> F[Ver estimado y cobertura]
  G[Precios] --> H[Buscar producto]
  H --> I[Elegir presentación comparable]
  I --> J[Comparar sucursales, fecha y fuente]
```

## Escenarios para revisar el prototipo

1. Inicio vacío: encontrar Registro manual en un toque; no mostrar ahorros inventados.
2. Registrar compra: tienda y fecha visibles; agregar producto o guardar solo importe explícitamente; errores junto al campo.
3. Revisión OCR: explicar que los datos no se han guardado; corregir antes de confirmar. Si foto borrosa, repetir o registrar manualmente.
4. Precios: ejemplo simulado de arroz 1 kg por $28 y 500 g por $16; mostrar $28/kg y $32/kg. No mezclar fecha reciente con precio actual garantizado.
5. Lista: indicar parcialidad cuando un producto no tiene precio. Casilla solo modifica estado, no gasto.
6. Gastos: presupuesto $1,500, gasto $345.50 y disponible $1,154.50, todos simulados. Edición de presupuesto disponible.

Perfil deberá permitir nombre local opcional, tipografía, presupuesto y repetir tutorial. Historial permite detalle, edición y eliminación confirmada. Prototipos de esas pantallas secundarias pendientes de iteración de diseño.

La denegación de cámara conserva selector de imágenes y entrada manual. Cancelar revisión no registra gasto. Volver desde un formulario con cambios ofrece conservar o descartar; no pierde entradas silenciosamente.
