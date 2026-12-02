# HU-06: búsqueda avanzada

Ambos endpoints requieren JWT como los demás endpoints de la API:

- `GET /api/trabajadores/busqueda-avanzada`: lista paginada.
- `GET /api/trabajadores/busqueda-avanzada/mapa`: hasta 500 marcadores, con los mismos filtros y orden. La respuesta indica `totalElementos` y `tieneSiguiente` si hay más puntos; ajustar filtros antes de dibujar un mapa completo.

Parámetros opcionales combinables: `categoriaId` (entero positivo), `oficio`, `departamento`, `distrito` (textos, comparación exacta sin distinguir mayúsculas y espacios exteriores), `calificacionMin` (0 a 5), `precioMin`, `precioMax` (decimales no negativos), `disponible`, `verificado` (booleanos), `latitud`, `longitud`, `distanciaMaxKm` (decimales), `orden`, `pagina` (desde 0) y `tamano` (1 a 100; por defecto 20). El mapa ignora página y tamaño para seleccionar los primeros 500, aunque los valida.

`orden` admite `RELEVANCIA` (por identificador), `DISTANCIA` (ascendente), `CALIFICACION` (descendente), `PRECIO_ASC` y `PRECIO_DESC`. Empates se resuelven por identificador. `DISTANCIA` requiere coordenadas. En distancia y calificación los valores desconocidos aparecen al final.

El oficio del perfil es el equivalente funcional de subcategoría; no hay ID de subcategoría. `distrito` corresponde al campo `municipio` de la zona principal y `departamento` a su departamento. Estos filtros no representan todas las zonas de cobertura de un servicio.

Solo se incluyen perfiles con al menos un servicio activo y no eliminado. Categoría y rango de precio se aplican al mismo servicio: su `tarifa_minima` debe estar dentro del rango inclusivo; `precioDesde` es la menor tarifa mínima de los servicios coincidentes. La categoría devuelta es la de menor ID entre los servicios coincidentes. `disponible` indica que alguno de esos servicios tiene al menos un horario activo; no garantiza disponibilidad inmediata ni una cita libre. `verificado` es el indicador propio del perfil, inicialmente falso. El promedio y conteo provienen de reseñas; sin reseñas son `null` y `0`, y no cumplen `calificacionMin`.

Lista devuelve el formato estándar `contenido`, `pagina`, `tamanio`, `totalElementos`, `totalPaginas`, `primera`, `ultima`, `tieneAnterior`, `tieneSiguiente`. Cada elemento contiene `trabajadorId`, `fotoPerfil`, `oficio`, `categoriaId`, `categoria`, `calificacion`, `cantidadResenas`, `precioDesde`, `disponible`, `verificado`, `departamento`, `distrito`, `latitudAproximada`, `longitudAproximada` y `distanciaKm`.

Mapa usa el mismo formato, con elementos `trabajadorId`, `latitudAproximada`, `longitudAproximada`, `oficio`, `calificacion`, `precioDesde`, `disponible`, `verificado`, `fotoPerfil`; excluye perfiles sin ambas coordenadas. Mobile puede usar cada marcador como punto de calor de peso 1. Los resultados de mapa son el subconjunto geolocalizado de la búsqueda, sujeto al límite de 500.

Latitud y longitud del cliente deben enviarse juntas y estar en [-90,90] y [-180,180]. El radio requiere ambas y debe ser mayor que 0 y como máximo 20000 km. Se calcula Haversine con radio terrestre 6371.0088 km sobre coordenadas públicas aproximadas. Sin radio pueden aparecer perfiles sin coordenadas con distancia `null`; con radio se excluyen. Sin punto de referencia toda distancia es `null`.

Las coordenadas almacenadas son públicas y aproximadas, no domicilios. Los datos existentes permanecen nulos hasta que se definan ubicaciones públicas mediante un proceso posterior. La API no transforma coordenadas exactas: nunca deben almacenarse como públicas. El DTO no expone domicilio, teléfono ni correo. Java no almacena el nombre de usuario; mobile debe enriquecerlo mediante el mecanismo de usuarios o un futuro endpoint batch.

Un parámetro inválido produce HTTP 400 con el formato global de error. Un JWT ausente o inválido produce 401; falta de permisos, 403. No hay un endpoint de edición de verificación ni de coordenadas en esta fase.
