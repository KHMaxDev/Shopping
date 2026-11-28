# Visión y alcance de trabajo

Estado: línea base propuesta para revisión, 2026-11-27. Derivada de secciones 1, 2 y 16 del plan.

Ayudar a personas adultas y hogares a registrar compras y comparar precios observados, incluso sin internet. Piloto propuesto: Chetumal, municipio de Othón P. Blanco, Quintana Roo. Idioma es-MX y moneda MXN. El municipio no equivale necesariamente a la localidad de Chetumal al filtrar datos.

## MVP

Tutorial omitible y repetible; perfil local sin cuenta; accesibilidad tipográfica; registro manual y OCR de tickets con revisión; historial editable; categorías y catálogo; comercios y sucursales manuales; búsqueda e historial de precios; comparación por unidades compatibles; múltiples listas manuales y desde fotografías; presupuesto semanal, quincenal o mensual; gastos diarios, semanales, mensuales y anuales, por tienda y categoría.

Se incluyen todos los RF de prioridad P1 del documento. Fotografías de listas: reconocimiento de texto impreso con edición manual; escritura manuscrita es una hipótesis a evaluar, no una garantía de reconocimiento.

## Fuera del MVP

Todas las capacidades P2/P3: voz, LLM, cuentas, backend, sincronización, mapas, fuentes externas de precios, recomendaciones avanzadas, gráficos avanzados, exportación CSV/PDF, notificaciones, códigos de barras y listas compartidas. Las fuentes externas se investigan ahora, pero su integración pertenece a la fase 5.

RNF-14 (exportación/restauración) se pospone y registra como deuda de recuperación: la primera versión local no debe anunciar respaldo o recuperación tras desinstalación. Resolverlo antes de una distribución amplia.

## Casos principales

1. Registrar una compra sin conexión y ver el gasto actualizado.
2. Fotografiar un ticket, corregirlo y confirmar antes de guardar.
3. Comparar el mismo producto por kg/litro/pieza con fecha, tienda y fuente.
4. Preparar una lista cuyo estimado se mantenga separado del gasto real.
5. Consultar presupuesto disponible sin crear una cuenta.

La cobertura externa, una suscripción o una cuenta no condicionan estos casos. La aceptación se mide con los escenarios de `12-TESTING.md`; el éxito no se deduce de una maqueta.
