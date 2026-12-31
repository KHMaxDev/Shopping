# Sistema de diseño preliminar

Material 3, idioma es-MX, Roboto/fuente del sistema, navegación Inicio · Precios · Listas · Gastos · Perfil. Compras y establecimientos se alcanzan desde Inicio y Precios. Se omite el asistente futuro del MVP.

| Token | Propuesta |
|---|---|
| Primario / sobre primario | #205642 / #FFFFFF |
| Fondo / superficie | #F5F7F3 / #FFFFFF |
| Texto principal / secundario | #182D25 / #4C6258 |
| Advertencia / superficie | #704B00 / #FFF0CC |
| Error | #A52A27 con texto explicativo |
| Espaciado | 4, 8, 16, 24, 32 dp |
| Texto | cuerpo 18 sp; secundario 16 sp como mínimo; título 28 sp; cifra principal 32 sp; barra inferior 13 sp |
| Controles | botones y filas de 56 dp de alto como mínimo, con texto y con relleno o borde |

Para personas mayores:

- Los botones, campos y selectores comunes están en `core/designsystem` (`Buttons.kt`, `Inputs.kt`, `Components.kt`). Úsalos en lugar de los de Material.
- Una sola acción rellena (`PrimaryButton`) por pantalla. En los formularios queda fija abajo con `FormPage`; con letra grande y el teclado abierto pasa al final del contenido.
- «Eliminar» usa `DangerButton`, separado de la acción principal, y pide confirmación.
- Los importes abren el teclado numérico y los errores aparecen junto al campo.
- La fecha se elige con «Hoy», «Ayer» u «Otro día», no se escribe.
- Por encima del 130 %, los controles que van en pareja se apilan.
- La barra inferior se ve siempre; sus etiquetas crecen hasta el 130 %.

No animación intermitente para listas. Estados vacío, carga, error, sin permisos y sin datos deben incluir siguiente acción. Escalado hasta 200%, contenido desplazable, etiquetas que puedan crecer, foco lógico y TalkBack. Color no es la única señal; incluir palabras como Antiguo o Revisar.

La búsqueda UI/UX orientó espaciado y legibilidad; sus sugerencias de landing comercial no se aplican a una app Android. Se conserva la identidad verde propuesta en el plan.

Ver `prototypes/pantallas.svg` (editable) y `pantallas.png` (vista). Seis wireframes estáticos de fase 0, no interfaz funcional ni prueba de accesibilidad. Validar en Compose tamaños de pantalla, orientación, teclado, TalkBack y fuentes grandes durante fase 1. Modo oscuro sigue siendo P2.
