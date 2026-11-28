# Protocolo de corpus OCR

Estado 2026-11-27: **0 tickets reales recibidos**, ninguna precisión medida. El PDF propone 50-100 tickets; se propone iniciar con 60 y ampliar si falta diversidad.

| Tipo de comprobante | Meta inicial |
|---|---|
| Supermercados, al menos 3 formatos | 25 |
| Tiendas pequeñas y conveniencia | 15 |
| Mercados/comercios independientes con comprobante | 10 |
| Difíciles: desvanecidos, doblados, largos o inclinados | 10 |

Etiquetas cruzadas: por peso, descuentos, cantidades múltiples, abreviaturas, redondeos, fecha ausente y mala iluminación. No inventar un ticket para un comercio que no expide comprobante: usar caso de registro manual separado. Para listas fotografiadas reunir un corpus adicional de 10 impresas y 10 manuscritas, identificado como exploratorio y sin mezclar métricas.

## Procedimiento

1. Usar tickets propios o autorizados. Primer lote útil: 10 de al menos tres establecimientos.
2. Anonimizar nombre personal, RFC, afiliación, tarjeta, QR/códigos que revelen datos y domicilio personal; conservar tienda, fecha, artículos y precios necesarios. No modificar los valores a evaluar.
3. Guardar imágenes anonimizadas en `data/private/receipts/` con ID `T0001`. Originales separados, acceso restringido; no incluir en Git.
4. Registrar anotación manual en JSON por ticket, revisada por una segunda persona si está disponible: tienda, sucursal, fecha ISO, total en centavos, partidas, cantidades, unidades, descuentos y campos ilegibles como null.
5. Anotar imagen, calidad, autorización, grupo de partición y observaciones en un manifiesto local. Nunca asignar fotos del mismo original a diferentes grupos.
6. Al implementar OCR, comparar contra anotaciones; documentar total exacto, fecha, F1 de partidas y tiempo por grupo, incluyendo fallos.

Plantilla de anotación vacía (no es ticket real):

```json
{
  "id": "T0001",
  "image": "T0001.jpg",
  "authorized": false,
  "anonymized": false,
  "store": null,
  "branch": null,
  "purchaseDate": null,
  "totalCents": null,
  "items": [],
  "quality": null,
  "split": null,
  "notes": "Plantilla: completar solo con evidencia"
}
```

No avanzar una imagen al corpus utilizable hasta comprobar autorización y anonimización. Retirar del conjunto y borrar copias cuando lo solicite quien la aportó. No publicar ni enviar a APIs externas.
