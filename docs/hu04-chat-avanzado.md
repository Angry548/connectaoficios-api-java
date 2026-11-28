# HU-04 chat avanzado: contrato para integracion

V005 ya fue aplicada manualmente en produccion; no volver a ejecutarla. Todos los endpoints requieren JWT y rol CLIENTE o TRABAJADOR; las operaciones del chat verifican pertenencia a la conversacion. Las rutas usan el prefijo `/api`.

## Mensajes

- `POST /api/mensajes`: JSON `{"conversacionId":1,"contenido":"Hola https://ejemplo.com"}`. Devuelve 201 y `MensajeSalida`.
- `GET /api/mensajes/conversacion/{id}`: historial visible, orden ascendente.
- `GET /api/mensajes/conversacion/{id}/paginados`: filtros opcionales `remitenteId`, `leido`, `texto`, `fechaDesde`, `fechaHasta`, `page`, `size`.
- `PUT /api/mensajes/{id}/leido`: marca recibido como leido; responde 204.
- `GET /api/mensajes/conversacion/{id}/no-leidos` y `GET /api/mensajes/no-leidos/total`: conteos de mensajes visibles.

`MensajeSalida` contiene `id`, `conversacionId`, `remitenteId`, `contenido`, `tipo`, `fechaEnvio`, `leido`, `reenviado`, `eliminadoParaTodos`, `adjuntos` y `reacciones`. Al eliminar para todos, `contenido` es null y las colecciones estan vacias.

## Adjuntos

`POST /api/mensajes/adjunto`: multipart `conversacionId`, `tipo` (IMAGE o DOCUMENT) y `archivo`. `POST /api/mensajes/imagenes`: multipart `conversacionId`, una o mas partes `archivos` y `caption` opcional; produce un unico mensaje IMAGE. `POST /api/mensajes/sticker` acepta JSON `{"conversacionId":1,"codigo":"feliz"}`. Devuelven 201 y `MensajeSalida`.

Cada `AdjuntoSalida` contiene `id`, `tipo`, `nombre`, `mimeType`, `tamanoBytes`, `url` (ruta autenticada). `GET /api/adjuntos/{id}/contenido` devuelve bytes con `Content-Type`, `Content-Length`, `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff` y `Cache-Control: no-store`. Un adjunto oculto, vaciado o eliminado para el solicitante no es descargable.

Se aceptan JPG/JPEG, PNG, WEBP, PDF, DOC, DOCX, XLS, XLSX, PPT, PPTX, TXT, CSV, RTF, ODT, ODS y ODP segun extension, MIME y comprobacion de contenido. Se rechazan extensiones ejecutables y formatos Office con macros detectadas. Apache POI comprueba el contenedor OLE y entradas propias de cada tipo; Office moderno y ODF se comprueban como ZIP con estructura minima. Estas comprobaciones no son antivirus. `CHAT_MAX_IMAGEN_BYTES` y `CHAT_MAX_DOCUMENTO_BYTES` tienen valor predeterminado 5242880; `CHAT_MAX_IMAGENES` es 10; `CHAT_MAX_FILE_SIZE` es `5MB`; `CHAT_MAX_REQUEST_SIZE` es `51MB`. El limite multipart individual debe ser al menos el mayor limite de archivo configurado.

## Reacciones y reenvio

- `PUT /api/mensajes/{id}/reacciones`: JSON `{"emojiCodigo":"LOVE"}`; crea o sustituye la reaccion propia y responde `{usuarioId,emojiCodigo,fechaCreacion}`.
- `GET /api/mensajes/{id}/reacciones`: lista de reacciones.
- `DELETE /api/mensajes/{id}/reacciones`: elimina la reaccion propia, 204.
- `POST /api/mensajes/{id}/reenvios`: JSON `{"conversacionDestinoId":2}`; devuelve 201 y mensaje nuevo con `reenviado=true`. Exige acceso a origen y destino y que el origen sea visible y no eliminado. Los adjuntos reutilizan la referencia fisica.

Codigos de reaccion: LOVE, LAUGH, WOW, SAD, THANKS, FIRE. STOMP publica despues del commit los mensajes en `/topic/conversaciones/{id}` y los cambios de reaccion en `/topic/conversaciones/{id}/reacciones`: `{"tipo":"REACCION_ACTUALIZADA","mensajeId":1,"usuarioId":1,"emojiCodigo":"LOVE"}`; `emojiCodigo` null indica eliminacion. Las suscripciones exigen pertenencia.

## Borrado y vaciado

- `DELETE /api/mensajes/{id}/para-mi`: oculta solo al usuario autenticado, 204.
- `DELETE /api/mensajes/{id}/para-todos`: solo el remitente, 204. Conserva ID y fecha; limpia contenido, oculta adjuntos y envia el DTO eliminado despues del commit.
- `DELETE /api/conversaciones/{id}/mensajes`: guarda un corte por usuario, 204. No borra fisicamente el historial ni archivos. Los envios y el vaciado bloquean la conversacion al asignar el corte o nuevo ID.

El historial, ultimos mensajes, no leidos, reacciones, reenvio, descarga y recursos excluyen los mensajes ocultos o anteriores al corte del usuario. La limpieza de almacenamiento local corresponde a mobile.

## Recursos y enlaces

`GET /api/conversaciones/{id}/recursos?tipo=TODOS&page=0&size=20` admite `TODOS`, `IMAGEN`, `DOCUMENTO`, `ENLACE`. Devuelve `PaginaSalida`: `contenido`, `pagina`, `tamanio`, `totalElementos`, `totalPaginas`, `primera`, `ultima`, `tieneAnterior`, `tieneSiguiente`. Cada elemento contiene `id`, `mensajeId`, `tipo`, `nombreOriginal`, `mimeType`, `tamanoBytes`, `url`, `fecha`, `remitenteId`; los campos no aplicables son null. Solo participantes; excluye ocultos, vaciados y eliminados. Orden descendente de fecha y mensaje, con desempate por tipo e ID.

Los enlaces HTTP/HTTPS de nuevos TEXT y reenvios se extraen sin consultar la red y se guardan transaccionalmente, sin duplicados exactos por mensaje. La migracion no extrae enlaces de textos historicos. No se implementan previews ni fetch de URLs.

## Errores y migracion

Las reglas de negocio usan el manejador global existente; un recurso inexistente o no visible puede responder 404, datos invalidos 400 y acceso denegado 403. `scripts/V005__hu04_chat_avanzado.sql` requiere el estado posterior a HU-03 y V004. No ejecutar V004 nuevamente. V005 agrega reaccion, reenvio, borrado global, ocultamiento, marcador de vaciado y enlaces. MySQL realiza commits implicitos para DDL; ensayar antes con esquema representativo y disponer de respaldo.

## Pendientes de verificacion

La prueba transaccional concurrente de vaciado y envio se ejecuto sobre H2; falta repetirla en MySQL. No se indexan automaticamente los enlaces de mensajes historicos. La migracion se ensayo con datos reducidos, no con una restauracion completa de HU-03. Falta verificar limites, formatos y flujos de mobile con proveedores reales. Cloudinary introduce latencia de red y Render Free puede tener cold start; no hay comparativa de latencia de produccion. PROFILE, preview remoto, video y grupos quedan fuera. La cola push es best effort y puede descartar avisos si se satura.
