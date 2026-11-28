# Modelo conceptual y restricciones

Esquema previo a migraciones, no DDL implementado. Identificadores UUID; importes `Long` en centavos MXN. Cantidades y contenidos como decimales exactos serializados o enteros con escala explícita; nunca Float/Double para cálculos monetarios.

```mermaid
erDiagram
  stores ||--o{ purchases : recibe
  purchases ||--o{ purchase_items : contiene
  products ||--o{ purchase_items : identifica
  categories ||--o{ products : clasifica
  products ||--o{ product_aliases : reconoce
  purchases ||--o{ receipts : documenta
  products ||--o{ price_history : tiene
  stores ||--o{ price_history : observa
  price_sources ||--o{ price_history : acredita
  purchase_items o|--o{ price_history : origina
  shopping_lists ||--o{ shopping_list_items : contiene
  products o|--o{ shopping_list_items : vincula
```

| Entidad | Campos y reglas principales |
|---|---|
| user_profiles | id, nombre opcional; un perfil local inicial |
| categories | id, nombre; categoría Sin clasificar disponible |
| products | id, nombre, marca opcional, contenido, unidad, category_id; contenido desconocido no permite normalización |
| product_aliases | id, product_id, texto normalizado, store_id opcional; no fusionar productos por coincidencia ambigua |
| stores | id, nombre, tipo, municipio, sucursal/referencia; coordenadas opcionales; cada sucursal tiene id propio |
| purchases | id, store_id, fecha local, zona horaria, total_cents, estado, created_at, updated_at |
| purchase_items | id, purchase_id, product_id, cantidad, precio unitario, descuento, importe final, categoría histórica |
| receipts | id, purchase_id, ruta privada, hash, texto OCR opcional; borrador temporal fuera de gastos |
| price_sources | id, tipo manual/ticket/externo, nombre, URL/licencia cuando aplique |
| price_history | id, product_id, store_id, source_id, purchase_item_id opcional, price_cents, currency, contenido y unidad observados, observed_at, valid_until opcional, condiciones, invalidated_at |
| shopping_lists | id, nombre, created_at, estado |
| shopping_list_items | id, list_id, product_id opcional, texto original, cantidad, unidad, comprado; texto libre permitido |
| budgets | id, periodo, fecha_inicio, fecha_fin_exclusiva, limit_cents; impedir solapamientos del mismo tipo |

Preferencias y tutorial en DataStore. Favoritos y recomendaciones persistidas se posponen (P2).

Índices previstos: compra por fecha/tienda; precio por producto/tienda/observed_at; alias normalizado. FK obligatorias activas. Catálogos referenciados se archivan o rechazan eliminación; no borrar compras en cascada al borrar una tienda. Fecha de compra distinta de fecha de creación.

Los gastos agregan compras confirmadas, no price_history. La categoría histórica evita cambiar gastos pasados al reclasificar catálogo. Al corregir una partida, invalidar su precio anterior y crear nueva observación; al eliminar compra invalidar sus precios en la misma transacción. Consultas excluyen invalidaciones. No hay migraciones destructivas en datos reales.
