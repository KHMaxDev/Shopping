# Esquemas de Room

El plugin de Room exporta el esquema JSON al compilar. Incluir los JSON en Git para auditar cambios y probar migraciones.

La versión 1 contiene únicamente `user_profiles`, requerida por RF-03 en fase 1. El perfil local único usa clave interna fija 1; los futuros registros comerciales usarán UUID según el diseño. Las tablas de compras, catálogo, presupuestos y listas se añadirán al implementar sus fases.

No existe una versión anterior de la aplicación que migrar. No se crea una migración ficticia 0→1 ni se habilita `fallbackToDestructiveMigration`. Ante un cambio de esquema: aumentar versión, implementar `Migration(n,n+1)` o AutoMigration cuando proceda, registrar la migración en el builder y probar preservación de datos con el esquema anterior. No editar manualmente JSON generado.
