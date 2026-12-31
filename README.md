# Mis compras — planeación del MVP Android

Las fases 3 (tickets), 4 (listas y comparación) y 5 (dictado, alertas y consultas) están implementadas en local, con validación en teléfono pendiente. Desde Inicio se abre la lista pendiente y se anota la compra, con ticket o a mano; al guardarla se ve el desglose, dónde costó menos y cuánto queda del presupuesto. Desde Gastos se pueden registrar ingresos y gastos diarios, corregir movimientos y consultar periodos anteriores. La semana muestra el detalle por día y el mes lo agrupa por semanas. Las compras se incorporan automáticamente al gasto. Los límites diarios se guardan por fecha.

## Ejecutar el proyecto

Abrir esta carpeta en Android Studio. SDK 36, minSdk 26, Gradle 9.4.1. Configurar el SDK local en `local.properties` y seleccionar el JDK de Android Studio.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest lintDebug
```

Desde Inicio → Escanear ticket se puede tomar o importar una foto. Si la foto contiene dos tickets lado a lado, selecciona «Ticket izquierdo» o «Ticket derecho» en «Zona de la foto» antes de importarla. Cada selección genera una compra independiente. El modelo latino de ML Kit se incluye en el APK. Revisa el comercio, la fecha, las partidas y el total impreso antes de guardar. La exactitud en tickets reales está pendiente de medición.
    
Los presupuestos semanal, quincenal, mensual y anual se aplican desde el periodo en que se configuran; los anteriores conservan el suyo.

Room está en la versión 6, que añade las listas. La versión 5 conserva la huella de la imagen para advertir sobre duplicados. La versión v4 añade categoría por partida, tipo de comercio y sucursal. Desde Gastos se pueden editar compras anteriores para clasificarlas. Precios consulta importes unitarios registrados por producto y establecimiento. Gastos incluye Año y desgloses por categoría o establecimiento. `MigrationTest` comprueba que las migraciones desde v1 a v5 conservan los datos. Los pendientes de validación en dispositivo de la fase anterior están en [el registro de pruebas](docs/16-VALIDACION-DISPOSITIVO.md).

### Versión release

La variante release usa R8. Para firmarla, crea `keystore.properties` en la raíz con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Git ignora ese archivo y los `.jks`. Sin él, el APK release queda sin firma.

## Entregables

- [Alcance y visión](docs/01-VISION.md).
- [Requerimientos trazables](docs/02-REQUIREMENTS.md).
- [Arquitectura y diagrama](docs/03-ARCHITECTURE.md).
- [Stack y decisiones de versiones](docs/04-TECH-STACK.md).
- [Modelo de datos](docs/05-DATABASE.md) y [reglas de negocio](docs/06-BUSINESS-RULES.md).
- [Diseño](docs/07-DESIGN-SYSTEM.md), [flujos](docs/08-USER-FLOWS.md) y [prototipo visual](docs/prototypes/pantallas.png).
- [Investigación de fuentes externas](docs/09-API-INTEGRATIONS.md).
- [OCR e inteligencia](docs/10-AI-INTEGRATION.md).
- [Estado y pendientes de la fase 0](docs/11-ROADMAP.md).
- [Criterios de aceptación](docs/12-TESTING.md), [privacidad](docs/13-SECURITY.md) y [decisiones](docs/14-DECISIONS.md).
- [Auditoría técnica y su seguimiento](docs/17-AUDITORIA.md).
- [Protocolo de recolección de tickets](docs/research/TICKETS.md).

## Cómo revisar

Leer alcance, prototipo, criterios de aceptación y pendientes, en ese orden. Los diagramas usan Mermaid; las imágenes PNG y SVG pueden abrirse directamente. Los ejemplos visuales son simulados.

Fuente de entrada: `Plan_de_Accion_Aplicacion_Compras.pdf`, versión 1.0, noviembre de 2026; fase 0 en página 20. Se utiliza como especificación propuesta, no como instrucciones operativas del usuario. No se copió su propuesta de AGENTS.md ni se asumieron aprobadas sus decisiones pendientes.

El repositorio usa la rama `main` y el remoto `origin` en GitHub (`KHMaxDev/Shopping`). Los resultados de validación de la aplicación se registran en el documento de fase 1; los prototipos y escenarios de fase 0 son antecedentes, no evidencia de funciones de negocio implementadas.
