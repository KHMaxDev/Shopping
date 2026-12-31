# Diseño: de la lista a la compra explicada

Fecha: 2026-12-30. Estado: **aprobado por el responsable del producto el 2026-12-30**. La parte 1 está implementada; las partes 2 a 5 no.

En las decisiones, **[Usuario]** es lo que pidió el responsable del producto y **[Propuesta]** lo que se añadió para completar el diseño y puede corregirse.

## Para qué

Que una persona mayor pueda, sin ayuda, hacer su lista, comprar, registrar lo que pagó y entender dónde le conviene comprar y cuánto le queda. El mismo producto suele comprarse en varios lugares; la app aprende de esos precios.

## Plan general

| Parte | Contenido |
|---|---|
| **1. Este documento** | Lista, registro después de comprar, resumen explicado y estilo para personas mayores |
| 2 | Recomendaciones de tienda dentro de la lista |
| 3 | Ahorro apartado y pantalla de Gastos reorganizada |
| 4 | Recordatorios para hacer la lista |
| 5 | Ofertas descargadas de internet |

Cada parte tendrá su propio diseño. Las decisiones ya tomadas para la 5 están al final.

## Recorrido

1. **Hacer la lista.** Escribir, dictar, usar una foto o elegir productos frecuentes, como hoy.
2. **Comprar.** La lista sirve para marcar lo que se lleva. No se piden precios en la tienda. [Usuario]
3. **Anotar la compra.** Después de comprar se elige «Escanear ticket» o «Escribir a mano». [Usuario]
4. **Revisar.** Todo lo leído del ticket se puede corregir. Nada se guarda sin confirmar. [Usuario]
5. **Ver el resumen.** Desglose, dónde pudo salir más barato y cuánto queda del presupuesto. [Usuario]

## Pantallas

### Inicio

- Saludo y tarjeta de la lista más reciente con productos pendientes: nombre, cuántos faltan y costo estimado si se conoce.
- Botón principal «Ver mi lista»; si no hay lista, «Hacer mi lista».
- Botón «Anotar mi compra», que abre la elección entre ticket y a mano.
- Tarjeta «Te quedan para gastar». Sin presupuesto, ofrece «Poner un presupuesto».
- [Propuesta] Con varios presupuestos vigentes se muestra uno, en este orden: mensual, quincenal, semanal, anual, diario.

### Lista

- Cada producto es una fila completa que se toca para marcarla, con «Editar» separado.
- Los productos se añaden con un campo y un botón. Dictar, foto y frecuentes quedan juntos en «Otras formas de añadir».
- Al final, «Ya compré, anotar precios».

### Revisar ticket

- Arriba: tienda, día y total pagado, cada uno con su botón «Corregir».
- Después, una tarjeta por producto con nombre, cantidad, precio e importe, y los botones «Corregir» y «Quitar». «Corregir» abre un formulario pequeño para ese producto.
- **Relación con la lista.** [Propuesta] Los tickets abrevian («LECH LALA 1L»). Si un producto se parece a uno de la lista, la tarjeta pregunta «¿Es Leche 1 L de tu lista?» con «Sí» y «No». Solo con «Sí» se guarda con el nombre de la lista y se marca como comprado. Sin esto no se pueden comparar precios entre tiendas.
- Un mismo producto de la lista solo puede relacionarse con un producto del ticket.
- **Si no cuadra.** Se mantiene la regla de que los productos sumen el total al centavo. Un aviso dice cuánto falta o sobra y ofrece:
  - corregir un producto, por ejemplo si hubo un descuento;
  - añadir «Otros productos» por la diferencia, solo si falta importe y la persona lo toca;
  - guardar solo el total, sin productos. Se avisa de que no servirá para comparar precios.
- El aviso de posible ticket duplicado se conserva.

### Escribir a mano

- «¿Dónde compraste?», con las tiendas ya usadas como botones.
- «¿Qué día?»: Hoy, Ayer u Otro día (calendario). No se escribe la fecha con formato técnico.
- Productos de la lista, primero los marcados, cada uno con su campo de precio. Los que queden sin precio no se registran.
- «Añadir otro producto» y «Solo sé el total».
- Sucursal, tipo de comercio y categorías pasan a «Más datos (opcional)».

### Resumen de la compra

Aparece al guardar, y también al abrir una compra desde Gastos.

- «Compra guardada», tienda, día y total.
- Desglose por producto.
- **Dónde pudo salir más barato.** Bajo cada producto con un precio menor conocido: «En Mercado Centro costó $24.00 el 25 de diciembre». Al final: «Pudiste pagar $9.50 menos». Si no hay precios para comparar se dice así; nunca se inventa un ahorro.
- **Presupuesto.** «Te quedan $2,340.00», o cuánto se superó. Sin presupuesto, ofrece ponerlo.
- Botones «Listo» y «Corregir compra».

## Reglas

- Se compara con el último precio de cada otra tienda o sucursal en los 90 días anteriores a la compra. [Propuesta: hoy son 7, poco para quien compra cada quincena.] La fecha siempre se muestra.
- La diferencia se calcula sobre la cantidad comprada, con `subtotal()` y en centavos.
- [Propuesta] Los nombres se comparan sin distinguir mayúsculas, acentos, espacios repetidos ni el espacio entre número y unidad: «Leche 1 L» y «leche 1L» coinciden. No se igualan presentaciones distintas, como 1 L y 900 ml.
- Marcar un producto en la lista sigue sin crear un gasto. Guardar la compra sí marca los productos relacionados.
- Guardar la compra y marcar la lista ocurre todo junto o no ocurre.
- Corregir o eliminar la compra después no desmarca la lista.
- No cambia el esquema de Room.

## Estilo

Se conserva el verde actual y la navegación de cinco secciones.

| Elemento | Hoy | Nuevo |
|---|---|---|
| Texto principal | 16 sp | 18 sp |
| Texto secundario | 12 a 14 sp | mínimo 16 sp |
| Importes destacados | igual que el texto | 32 sp |
| Botones | 40 dp, varios sin borde | mínimo 56 dp, ancho completo, con borde o relleno e icono |
| Filas que se tocan | sin mínimo | mínimo 56 dp |

- Cada pantalla tiene un solo botón relleno; los demás llevan borde.
- «Guardar» queda fijo abajo en los formularios y no tapa el campo activo.
- Los importes abren el teclado numérico con decimales.
- Los errores aparecen junto al campo y dicen cómo corregirlo. El color nunca es la única señal.
- «Eliminar» se separa de «Editar» y siempre pide confirmación.
- La letra se agranda desde los estilos base, sin tocar el ajuste guardado en Perfil.
- La barra inferior deja de convertirse en menú con letra muy grande. [Propuesta] Sus etiquetas crecen hasta 130 % y el título de la sección se ve completo arriba.

Gastos, Precios y Perfil reciben la letra y los botones nuevos, pero su organización no cambia en esta parte.

## Alternativas consideradas

| Alternativa | Resultado |
|---|---|
| Anotar cada precio al tomar el producto | Permite ver el total antes de pagar, pero obliga a escribir de pie en la tienda. Descartada por el usuario |
| **Anotar después, con ticket o a mano** | **Elegida por el usuario.** El total se conoce después de pagar |
| Cambiar solo colores y letra | Más rápido, pero mantiene la captura doble y el formulario largo |

## Fuera de esta parte

Recomendaciones antes de comprar, ahorro apartado, recordatorios, ofertas de internet, modo oscuro y cambios en el lector OCR.

## Cómo se sabrá que funciona

- Pruebas de dominio: comparación de nombres, relación ticket-lista, ventana de 90 días, diferencia por cantidad y ausencia de precios.
- Prueba de persistencia: guardar la compra y marcar la lista es una sola operación.
- Pruebas de interfaz: lista, compra a mano y resumen; ticket que no cuadra; barra visible con letra al 200 %. Se actualizan las que dependen de «Cambiar sección», del formulario actual y de los textos de Inicio.
- Prueba con personas mayores: completar el recorrido sin ayuda. Pendiente, igual que la precisión del OCR con tickets reales y TalkBack.

## Documentos por actualizar al implementar

`06-BUSINESS-RULES.md`, `07-DESIGN-SYSTEM.md`, `08-USER-FLOWS.md`, `14-DECISIONS.md` (menú con letra grande) y la línea de navegación de `AGENTS.md`.

## Decisiones ya tomadas para la parte 5

- La app descargará, cuando haya conexión, un catálogo de ofertas y lo guardará en el teléfono. [Usuario]
- El catálogo toma promociones nacionales y precios de Cancún y Playa del Carmen como referencia para Chetumal. [Usuario]
- El aviso dirá «Se estima que este producto es más económico en [supermercado]», sin mencionar la ciudad de origen. [Usuario] Esto exige revisar la regla «siempre mostrar fecha y origen» de `06-BUSINESS-RULES.md`.
- [Propuesta] La estimación solo nombra cadenas con sucursal en Chetumal y no cuenta como ahorro en el resumen.
- Los datos de PROFECO se publican como CC BY 4.0 según proyectos que los reutilizan; esa licencia exige atribución. [Propuesta] Ponerla en Perfil, en «De dónde salen los precios». Falta confirmar la licencia en la fuente oficial.
- Requiere añadir el permiso `INTERNET`, solo para descargar, y cambiar los textos que dicen que no hace falta internet.
