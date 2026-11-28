# Datos, permisos y privacidad

Aplicación local sin cuenta ni backend en MVP. Cámara se pide al capturar, no al abrir. Importación con selector del sistema y alternativa compatible con API mínima, sin permisos amplios de archivos. Micrófono, ubicación y notificaciones pospuestos.

Imágenes en almacenamiento privado. Dar opción de eliminar original sin borrar la compra; política de retención de texto OCR por definir antes de persistirlo. No subir automáticamente tickets, fotos ni texto a servicios externos. No registrar RFC, tarjetas, afiliaciones, domicilios personales o texto completo en logs.

Corpus de investigación en `data/private/` excluido de Git: anonimizar antes de compartir, registrar consentimiento y mantener originales separados. `.gitignore` evita incorporación accidental, pero no cifra ni controla acceso; los permisos del equipo siguen siendo necesarios.

No guardar claves privadas en el APK. Antes de distribución definir reglas de backup Android y transferencia para no incluir tickets inadvertidamente. Migraciones no destructivas. Exportación/restauración no implementada; explicar riesgo de pérdida por desinstalación en el alcance.

Revisar por separado licencias de datos y de imágenes externas; conservar atribución y procedencia. La investigación no autoriza publicar tickets ni contactar proveedores.
