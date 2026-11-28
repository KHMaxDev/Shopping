# Fuentes externas: investigación inicial

Fecha de consulta: 2026-11-27. Investigación documental; no hay integraciones implementadas, cuentas creadas ni servicios contratados. La disponibilidad de una página no acredita cobertura local ni permiso de cualquier reutilización.

| Fuente | Evidencia revisada | Condiciones / limitaciones | Decisión |
|---|---|---|---|
| PROFECO QQP | Catálogo oficial enumera archivo 2026, metadatos y diccionario | Falta revisar filas de Chetumal, antigüedad y licencia del recurso; no se verificó API pública estable | Candidata prioritaria para importación futura |
| INEGI DENUE | API documenta comercios, coordenadas y búsqueda con token | No proporciona precios de productos; preservar metadatos, atribuir INEGI e identificar transformaciones; disponibilidad no garantizada | Candidato para localizar comercios en fase 5 |
| Google Places | Política limita precarga/caché/almacenamiento, con excepciones como place_id | Atribuciones obligatorias; facturación/cuotas por revisar antes de activar; no usar como catálogo general de precios | Posponer; no copiar indiscriminadamente a Room |
| Open Food Facts | API para catálogo alimentario; licencias diferenciadas para base, contenidos e imágenes | Base ODbL; contenidos DbCL; imágenes CC BY-SA; revisar obligaciones de combinación/redistribución y límites del endpoint elegido | Posponer enriquecimiento por código de barras |
| Open Prices | Proyecto colaborativo de precios con comprobantes y API documentada | Cobertura de Chetumal, licencia específica, cuotas y actualización sin verificar | Exploratorio; no asumir suficiente oferta local |
| Cadenas comerciales | No se verificó contrato/API autorizado para Walmart, Bodega Aurrerá, Soriana o Chedraui | No asumir que página pública habilita scraping o almacenamiento | Sin integración planificada hasta evidencia |

## PROFECO: qué se comprobó y qué falta

El [catálogo oficial](https://datos.profeco.gob.mx/index.php) publica QQP 2026 en RAR (71.21 MB anunciados) y metadatos/diccionario descargables. El catálogo indica actualización en noviembre de 2026; eso no acredita la fecha de cada observación. El [buscador QQP](https://qqp.profeco.gob.mx/) no devolvió texto interpretable en esta consulta.

Recursos enlazados por el catálogo:

- [Metadatos](https://datos.profeco.gob.mx/docs/qqp/Metadatos.csv).
- [Diccionario](https://datos.profeco.gob.mx/docs/qqp/QQP_diccionario_dataset.csv).
- [Monitoreo 2026](https://datos.profeco.gob.mx/docs/qqp/2026.rar).

El lector web no pudo procesar CSV/RAR. Posteriormente se descargaron los metadatos con acceso de red autorizado; se conserva una [copia sin modificar](research/profeco-metadatos-2026-11-27.csv), codificación Windows-1252. Indican cobertura temporal 2015-01-01 a 2026-10-31, actualización mensual y última modificación 25/11/2026. No contienen evidencia de cobertura local ni licencia explícita. No se han contado registros ni observado precios de Chetumal; **cobertura local no verificada**, no equivalente a ausencia de cobertura. El RAR de precios no se descargó en este inicio de fase.

Procedimiento de validación pendiente: obtener el archivo, comprobar esquema con diccionario; filtrar Quintana Roo, municipio Othón P. Blanco y localidad Chetumal según campos disponibles; normalizar acentos sin confundir municipio con localidad; contar registros/productos/sucursales, fechas mínima y máxima, porcentaje <=7 días y presentaciones comparables; revisar licencia y guardar evidencia de origen. No deducir stock ni precio actual de esas observaciones.

## Fuentes primarias para las otras decisiones

- [DENUE: documentación y token](https://www.inegi.org.mx/servicios/api-denue/).
- [INEGI: términos de uso](https://www.inegi.org.mx/inegi/terminos.html).
- [Google Places: almacenamiento y atribuciones](https://developers.google.com/maps/documentation/places/web-service/policies).
- [Open Food Facts: API](https://openfoodfacts.github.io/documentation/docs/Product-Opener/api/).
- [Open Food Facts: licencias](https://openfoodfacts.github.io/documentation/docs/Product-Opener/api/tutorials/license-be-on-the-legal-side/).
- [Open Prices: descripción y acceso a API](https://openfoodfacts.github.io/documentation/docs/Product-Opener/api/tutorials/product-prices/).

## Contrato conceptual de importación

Cada observación deberá aportar producto/presentación/unidad, importe, moneda, establecimiento/sucursal, fecha de observación, fuente y condiciones promocionales. URL e identificador externo cuando existan. Conservar identificadores para idempotencia. Rechazar datos incompletos para comparación, conservar errores de importación sin datos personales y no sobrescribir correcciones del usuario.

Previo a habilitar una fuente: comprobar permiso de almacenamiento/atribución, costo y cuota, paginación, duplicados, timestamps, reintentos limitados y comportamiento sin red. No hay endpoints inventados ni claves incluidas. Ninguna fuente externa es dependencia del MVP.
