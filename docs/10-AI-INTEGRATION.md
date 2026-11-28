# OCR e inteligencia

MVP: imagen → OCR local → intérprete → borrador → revisión humana → validación → transacción. OCR reconoce texto; no garantiza campos ni interpretación semántica.

Separar extracción, análisis de líneas, normalización y validación. El diccionario de alias se amplía solo tras correcciones confirmadas. Conservar texto original durante revisión para explicar una asociación. Campos no reconocidos quedan vacíos, nunca inventados. Modelo latino incluido como propuesta para funcionar sin descarga inicial.

Tickets arrugados, largos, descuentos, artículos por peso y abreviaturas se miden separadamente. Listas manuscritas se evalúan como subconjunto exploratorio; entrada manual siempre disponible.

No hay LLM, envío a nube ni voz en el MVP. Recomendaciones posteriores se calculan con datos verificables y reglas; los pesos 45/20/15/10/10 del PDF no se consideran validados. El corpus y métricas están en `research/TICKETS.md` y `12-TESTING.md`.
