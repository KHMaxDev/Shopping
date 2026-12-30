# Datos, permisos y privacidad

Aplicación local sin cuenta ni backend en MVP. Cámara se pide al capturar, no al abrir. Importación con selector del sistema y alternativa compatible con API mínima, sin permisos amplios de archivos. El micrófono se pide solo al tocar un botón de dictado. En Android 12 o posterior se usa el reconocimiento local cuando está disponible; si el usuario elige el servicio de voz del teléfono, ese servicio puede enviar el audio a su proveedor. Ubicación y notificaciones, pospuestas.

La foto tomada para escanear se guarda en la caché privada y se borra al terminar la lectura o salir de la pantalla. Las que queden por un cierre inesperado se borran al abrir de nuevo el escáner. La aplicación no conserva la imagen del ticket, solo su huella SHA-256.

Para cuando se guarden originales (RF-19): imágenes en almacenamiento privado. Dar opción de eliminar original sin borrar la compra; política de retención de texto OCR por definir antes de persistirlo. No subir automáticamente tickets, fotos ni texto a servicios externos. No registrar RFC, tarjetas, afiliaciones, domicilios personales o texto completo en logs.

Corpus de investigación en `data/private/` excluido de Git: anonimizar antes de compartir, registrar consentimiento y mantener originales separados. `.gitignore` evita incorporación accidental, pero no cifra ni controla acceso; los permisos del equipo siguen siendo necesarios.

No guardar claves privadas en el APK. Antes de distribución definir reglas de backup Android y transferencia para no incluir tickets inadvertidamente. Migraciones no destructivas. Exportación/restauración no implementada; explicar riesgo de pérdida por desinstalación en el alcance.

Revisar por separado licencias de datos y de imágenes externas; conservar atribución y procedencia. La investigación no autoriza publicar tickets ni contactar proveedores.
