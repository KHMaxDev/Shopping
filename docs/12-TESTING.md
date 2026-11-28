# Criterios de aceptación propuestos

Todos pendientes de ejecución sobre la aplicación. Los ejemplos son fixtures simulados. CA identifica escenarios, no resultados aprobados.

| ID | Requisitos | Dado / cuando | Resultado verificable |
|---|---|---|---|
| CA-01 | RF-01..03 | Instalación nueva sin red; omitir tutorial y repetir desde Perfil | Acceso al inicio sin cuenta; preferencia persiste al reiniciar |
| CA-02 | RF-10,15..17 | Confirmar compra de $135.50 con fecha, tienda y partidas | Una compra persistida; detalle e historial suman 13550 centavos; categoría consultable |
| CA-03 | RF-10, RN-01..02 | Fecha o tienda ausente, cantidad negativa o cero | Error localizado; cero escrituras; entradas válidas conservadas |
| CA-04 | RF-11..14 | Cámara o galería con ticket legible en modo avión | Borrador editable; sin gasto ni precios hasta confirmar; persistencia tras reinicio |
| CA-05 | RF-11..14 | Denegar cámara o usar imagen borrosa | Alternativa manual/galería; repetir foto; ningún total inventado |
| CA-06 | RF-18 | Importar mismo hash; o igual tienda, fecha e importe | Advertencia antes de guardar; cancelar conserva conteo; confirmar distinta crea una sola compra |
| CA-07 | RF-16 | Editar 100 a 80; después eliminar compra | Gasto disminuye 20 y luego 80; precios anteriores invalidados; operación atómica |
| CA-08 | RF-34..38 | Crear puesto sin coordenadas y dos sucursales de una cadena | Guardado local; separación de precios por id; productos consultables por sucursal |
| CA-09 | RF-22..25 | Buscar arroz por nombre/marca/presentación; A 1 kg $28, B 500 g $16 | Resultados $28/kg y $32/kg; A menor unitario; no mezclar kg con litro |
| CA-10 | RF-26..27 | Consultar precio de hace 8 días y producto sin registros | Fuente, fecha y etiqueta Antiguo; vacío explícito, sin precio cero inventado |
| CA-11 | RF-42..46 | Crear dos listas, importar foto, corregir cantidad y marcar artículo | Listas separadas y persistentes; marcado no crea compra; texto no reconocido editable |
| CA-12 | RF-47 | Lista con 2 artículos conocidos de $28 y $16, y uno desconocido | Subtotal conocido $44, cobertura 2/3; no anunciar total completo |
| CA-13 | RF-04,62..66 | Presupuesto $1,500, compras $345.50; consultar día y periodos | Disponible $1,154.50; mismos agregados por tienda/categoría; listas no cuentan |
| CA-14 | RF-04,63,66 | Compra en límite día 15/16, fin de mes/año y domingo/lunes | Solo un periodo correspondiente según fecha local; disponible negativo visible si se excede |
| CA-15 | RF-05, RNF-05..06 | Cambiar familia tipográfica y fuente 200%, TalkBack, pantalla 360 dp y horizontal | Preferencias persisten al reiniciar; sin texto/controles inaccesibles; foco y etiquetas; acciones primarias en <=3 interacciones desde Inicio |
| CA-16 | RNF-04,17 | Modo avión y reinicio del proceso | Compras/listas/precios/gastos consultables; fallo remoto futuro no afecta acceso local |
| CA-17 | RNF-09 | Doble toque Guardar, fallo a mitad de escritura, total inconsistente | Una transacción o ninguna; no huérfanos ni gasto parcial; diferencia exige corrección |
| CA-18 | RNF-08 | Capturar ticket y revisar tráfico/logs/archivos | Imagen privada, sin contenido sensible en logs ni carga externa; borrado de imagen disponible |

## Métricas y método

- Rendimiento propuesto: inicio frío p95 <3 s y consultas locales p95 <500 ms; 30 repeticiones, build release sin depurador, dispositivo y versión anotados, corpus de 1,000 compras/10,000 partidas. Modelo físico de gama media pendiente; no hay resultados aún.
- Tamaño: descarga inicial objetivo <50 MB medida por variante de distribución; reportar impacto del modelo OCR incluido.
- OCR propuesto: total exacto en >=90% de tickets impresos legibles del conjunto reservado; fecha >=85%; F1 de partidas >=80% con correspondencia manual. Son objetivos nuevos a calibrar, no garantías del PDF. Todo guardado exige confirmación independientemente del resultado OCR.
- Separar 70% desarrollo, 15% validación y 15% prueba por ticket original, sin fotos del mismo ticket entre grupos. Reportar n y resultados por tipo de comercio y calidad; manuscritos por separado.
- Accesibilidad: contrastes medidos (texto >=4.5:1, controles >=3:1), objetivos táctiles >=48 dp, sin depender de color. Pruebas de UI real pendientes.

## Estrategia por fase

Unitarias para dinero, normalización, periodos, parser y duplicados; integración Room para atomicidad y actualización de precios; Compose para recorridos principales; manuales en dispositivos para cámara, TalkBack y modo avión. Una funcionalidad terminada debe compilar, pasar escenarios aplicables y manejar vacío/error/carga.

Fase 0: verificar enlaces locales, integridad de IDs RF, coherencia de ejemplos y render de wireframes. No ejecutar ni declarar pruebas Android sin aplicación.
