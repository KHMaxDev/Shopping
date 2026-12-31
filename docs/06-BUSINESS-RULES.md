# Reglas de negocio y precisiones

Conservar RN-01 a RN-16 del plan: compra con fecha/tienda/importe; cantidades y precios no negativos; producto en varias tiendas; sucursales independientes; OCR confirmado; aviso de duplicados; históricos no equivalen a precio actual; unidades comparables; condiciones de promociones visibles; listas no son gasto; recomendaciones con evidencia; tiendas sin coordenadas; avisos desactivables; gastos de compras confirmadas; ausencia de datos explícita; eliminación actualiza estadísticas.

Decisiones operativas propuestas:

- Cantidad de partida y contenido para normalizar deben ser mayores que cero. Precio cero permitido con identificación de artículo gratuito. Reembolsos y cantidades negativas quedan fuera del MVP.
- Total de partidas menos descuentos más ajustes explícitos debe coincidir al centavo con total confirmado. No corregir silenciosamente una diferencia OCR. Compra manual sin desglose admitida, clasificada como Sin clasificar y sin generar precios de producto.
- Cálculos con decimal exacto; redondear HALF_UP a centavo al cerrar la partida. Conservar contenido original, unidad y cantidad. No convertir masa en volumen sin evidencia específica.
- Comparar presentaciones del mismo producto confirmado, con dimensión compatible. Marca/tipo distintos se muestran separados. Precio normalizado = precio neto por presentación / contenido base. Promociones condicionadas fuera de ranking normal salvo condiciones verificadas.
- Mostrar último precio válido observado de cada sucursal; el historial completo queda consultable. Siempre mostrar fecha y origen, incluso si es de hoy.
- Antigüedad inicial: <24 h reciente; de 24 a <96 h referencia reciente; de 96 a <=168 h por verificar; >168 h antiguo. Son etiquetas, nunca garantías de disponibilidad. Futuros timestamps no se admiten como observación válida. Umbrales pendientes de validación por categoría.
- Presupuesto semanal lunes-domingo; quincenal días 1-15 y 16-fin de mes; mensual mes calendario, intervalos [inicio, fin). Fechas locales con zona America/Cancun como valor inicial editable. Disponible = límite - gastos confirmados; puede ser negativo.
- Un presupuesto semanal, quincenal, mensual o anual rige desde el periodo en que se guarda hasta que otro lo cambie. Modificarlo no altera periodos anteriores, y corregir un periodo pasado no altera los siguientes. El diario vale solo para su fecha. Los guardados sin fecha por versiones anteriores siguen vigentes hasta el primer cambio.
- Importes: la coma con tres cifras separa miles (`1,234.50`); con una o dos cifras es decimal (`12,50`).
- Posible duplicado: mismo hash o coincidencia de tienda, fecha y total; es advertencia, no rechazo definitivo. El usuario puede confirmar compra distinta.
- Guardar una compra marca en la lista los productos relacionados, en la misma transacción. Un nombre distinto del ticket solo se relaciona si la persona responde «Sí»; un artículo de la lista corresponde como máximo a un producto. Corregir o eliminar la compra no desmarca la lista.
- Un ticket sin fecha o tienda legible obliga a indicarlas; no se supone la fecha de hoy.
- Si los productos de un ticket no suman el total, no se guarda hasta corregirlos, añadir «Otros productos» por la diferencia o guardar solo el total. «Otros productos» no se compara ni se sugiere.
- El resumen de una compra compara cada producto con el último precio de las demás sucursales en los 90 días anteriores a la compra, con su fecha. La diferencia usa la cantidad comprada. Un precio de $0.00 no se ofrece como más barato. Las sugerencias por tienda de la lista siguen en 7 días.
- Los nombres se comparan sin mayúsculas, acentos, espacios repetidos ni espacio entre número y unidad; la ñ y la presentación sí cuentan.
- Marcar una lista como comprada no crea gasto automáticamente. Estimado usa cantidades y precios comparables conocidos; mostrar cobertura N/M y subtotal conocido cuando falten precios, nunca tratar faltantes como cero.
