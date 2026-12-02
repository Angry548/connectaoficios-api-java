# HU-05: integración del portal

Todas las rutas requieren JWT Bearer válido. `Autenticado` incluye ambos roles administrativos; `Principal` exige `AdministradorPrincipal`. Las consultas `/todas` admiten `Administrador` y `AdministradorPrincipal`. Las escrituras rechazan `Administrador` con 403.

## Categorías

La respuesta de categoría es `{"id":1,"nombre":"Electricidad","descripcion":"Instalaciones","activo":true}`; `descripcion` puede ser null.

| Operación | Request | Respuesta y éxito | Rol |
|---|---|---|---|
| GET `/api/categorias` | Sin cuerpo | 200, arreglo de categorías activas | Autenticado |
| GET `/api/categorias/todas` | Sin cuerpo | 200, arreglo de todas | Administrador o Principal |
| GET `/api/categorias/{id}` | ID en ruta; sin cuerpo | 200, categoría | Autenticado |
| GET `/api/categorias/paginadas` | Parámetros opcionales `texto`, `activo`, `page` y `size`; sin cuerpo | 200, página de categorías | Autenticado |
| GET `/api/categorias/buscar` | `texto` obligatorio y `limit` opcional; sin cuerpo | 200, arreglo de `{"id":1,"nombre":"Electricidad"}` | Autenticado |
| POST `/api/categorias` | `{"nombre":"Electricidad","descripcion":"Instalaciones"}` | 201, categoría activa | Principal |
| PUT `/api/categorias/{id}` | `{"nombre":"Electricidad","descripcion":"Instalaciones"}`; campos opcionales | 200, categoría actualizada | Principal |
| DELETE `/api/categorias/{id}` | Sin cuerpo | 204, sin cuerpo; desactivación lógica | Principal |
| PATCH `/api/categorias/{id}/activar` | Sin cuerpo | 200, categoría activa; también si ya estaba activa | Principal |

Al crear, `nombre` es obligatorio y no puede estar en blanco; máximo 100 caracteres. `descripcion` es opcional, máximo 255. Al editar, el nombre proporcionado no puede estar en blanco. El nombre es único sin distinguir mayúsculas, incluyendo categorías inactivas. Los campos nulos en PUT no modifican el valor existente.

## Zonas de cobertura

La respuesta de zona es `{"id":1,"departamento":"San Salvador","municipio":"San Salvador","localidad":"Centro","activo":true}`; `localidad` puede ser null.

| Operación | Request | Respuesta y éxito | Rol |
|---|---|---|---|
| GET `/api/zonas-cobertura` | Sin cuerpo | 200, arreglo de zonas activas | Autenticado |
| GET `/api/zonas-cobertura/todas` | Sin cuerpo | 200, arreglo de todas | Administrador o Principal |
| GET `/api/zonas-cobertura/{id}` | ID en ruta; sin cuerpo | 200, zona | Autenticado |
| GET `/api/zonas-cobertura/paginadas` | Parámetros opcionales `texto`, `departamento`, `municipio`, `localidad`, `activo`, `page`, `size`; sin cuerpo | 200, página de zonas | Autenticado |
| GET `/api/zonas-cobertura/buscar` | `texto` obligatorio y `limit` opcional; sin cuerpo | 200, arreglo de `{"id":1,"departamento":"San Salvador","municipio":"San Salvador","localidad":"Centro"}` | Autenticado |
| GET `/api/zonas-cobertura/departamento/{departamento}` | Nombre en ruta; sin cuerpo | 200, arreglo de zonas coincidentes, incluidas inactivas | Autenticado |
| GET `/api/zonas-cobertura/municipio/{municipio}` | Nombre en ruta; sin cuerpo | 200, arreglo de zonas coincidentes, incluidas inactivas | Autenticado |
| POST `/api/zonas-cobertura` | `{"departamento":"San Salvador","municipio":"San Salvador","localidad":"Centro"}` | 201, zona activa | Principal |
| PUT `/api/zonas-cobertura/{id}` | Mismos campos de creación, opcionales | 200, zona actualizada | Principal |
| DELETE `/api/zonas-cobertura/{id}` | Sin cuerpo | 204, sin cuerpo; desactivación lógica | Principal |
| PATCH `/api/zonas-cobertura/{id}/activar` | Sin cuerpo | 200, zona activa; también si ya estaba activa | Principal |

Al crear, departamento y municipio son obligatorios y no pueden estar en blanco; máximo 100 caracteres cada uno. Localidad es opcional, máximo 150. Al editar, departamento y municipio proporcionados no pueden estar en blanco. La combinación departamento y municipio es única sin distinguir mayúsculas, incluyendo zonas inactivas y sin considerar localidad. Los campos nulos en PUT no cambian el valor; localidad en blanco se convierte en null.

## Paginación y errores

La página responde `{"contenido":[],"pagina":0,"tamanio":20,"totalElementos":0,"totalPaginas":0,"primera":true,"ultima":true,"tieneAnterior":false,"tieneSiguiente":false}`. `page` inicia en 0 y `size` por defecto es 20, limitado a 1–100. En búsquedas, `texto` requiere al menos dos caracteres y `limit` por defecto es 10, limitado a 1–20.

Las operaciones pueden responder 400 por datos inválidos o regla de negocio, 401 por JWT ausente o inválido, 403 por rol insuficiente, 404 por ID inexistente, 409 por conflicto de integridad y 500 por error interno. El cuerpo de error contiene `fecha`, `estado`, `error`, `mensaje`, `ruta`, `errores` y, según el manejador, `traceId`; en validaciones, `errores` relaciona los campos con sus mensajes.
