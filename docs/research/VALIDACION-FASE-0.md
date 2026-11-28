# Revisión de entregables de planeación

Fecha: 2026-11-27.

- PDF: extracción de secciones relevantes y revisión visual completa de la página 20, que identifica la fase 0.
- Matriz: 70 RF únicos extraídos de páginas 4-6; 36 P1. Todos los P1 tienen fase y escenario CA asignado.
- Documentación: comprobación automática de enlaces Markdown locales sin destinos faltantes.
- Prototipo: SVG renderizado a PNG y revisado visualmente; seis pantallas sin recortes ni superposiciones observadas. Todos los datos están identificados como simulados.
- Ejemplos: 500 g por $16 equivalen a $32/kg; $1,500 menos $345.50 son $1,154.50. La lista visual contiene dos artículos conocidos de $28 cada uno y un faltante, subtotal $56 con cobertura 2/3.
- Fuente externa: metadatos de PROFECO descargados y conservados sin modificación; catálogo, documentación y políticas oficiales revisados. Registros de Chetumal aún no revisados.

No se ejecutaron compilación Android, pruebas OCR, tests de persistencia, TalkBack ni mediciones de rendimiento: todavía no existe implementación. No se han recibido tickets reales. Estos controles documentales no cierran la fase 0 ni equivalen a aceptación del producto.

Regeneración de matriz/prototipo: `python -X utf8 scripts/prepare_phase0.py`, requiere PyMuPDF y el PDF en la ruta original. Los artefactos ya generados pueden revisarse sin esas dependencias. El generador reemplaza únicamente su matriz de requisitos y sus dos archivos de prototipo.
