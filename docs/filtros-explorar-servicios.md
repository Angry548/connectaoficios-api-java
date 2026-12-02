# Filtros de Explorar servicios

`GET /api/servicios` acepta los parámetros opcionales `departamento` y `calificacionMinima`. Los filtros se combinan antes de paginar. Si se indica una calificación mínima, la reputación del perfil debe tener al menos una reseña y alcanzar el promedio solicitado.

## Territorio

El catálogo oficial tiene 14 departamentos, 44 municipios y 262 distritos. El archivo `src/main/resources/territorios/sv-distritos.tsv` contiene las claves geográficas de seis dígitos, los nombres y sus relaciones, extraídos de la [tabla del Censo 2024 del BCR](https://censo2024.bcr.gob.sv/wp-content/uploads/tablas-geoportal/2025/1104/TAB_VIV_AREA_2.pdf). La denominación alternativa del distrito de San Salvador proviene de la [reforma del Decreto Legislativo n.º 978](https://www.asamblea.gob.sv/sites/default/files/documents/decretos/CCCC241E-8233-48E4-901E-4768B8EA8938.pdf).

`GET /api/zonas-cobertura/territorios` entrega los departamentos y distritos por código junto con las zonas activas del catálogo. `GET /api/servicios` acepta `departamento` por nombre o código y `distrito` por código censal. Los demás parámetros siguen siendo opcionales.

En las zonas asignadas, Java distingue el nombre del antiguo municipio (hoy distrito), el municipio vigente y la localidad. En coberturas registradas desde el mapa, compara los componentes completos de la etiqueta con el catálogo oficial. Reconoce diferencias de acentuación, mayúsculas, separadores y prefijos administrativos. Cuando solo se puede identificar el departamento, el servicio puede coincidir con el filtro departamental. Las etiquetas con referencias contradictorias quedan sin distrito y pueden quedar sin departamento.

La consulta usa los IDs existentes de zonas y servicios para aplicar el filtro antes de paginar. Si se selecciona una zona concreta, la coincidencia se exige sobre esa zona asignada al servicio. La ubicación principal del perfil profesional se mantiene independiente.

El filtro identifica el distrito del centro descrito o el de una zona asignada. El esquema actual carece de límites territoriales para calcular qué distritos intersecta el círculo de cobertura. Las localidades sin correspondencia inequívoca conservan su texto original y siguen visibles en búsquedas generales. No se modifican las coberturas guardadas ni el esquema de MySQL.

## Distancia

Con el filtro activo, el móvil envía juntos `latitud`, `longitud` y `distanciaMaximaKm` a `GET /api/servicios`. El límite debe estar entre 5 y 50 km y ser múltiplo de 5. Java compara la distancia en línea recta al centro registrado del servicio antes de contar y paginar. Los servicios sin centro válido quedan fuera solo mientras el filtro esté activo.

El campo opcional `distanciaKm` es el extremo superior de una banda de 5 km. El listado usa la distancia al centro del servicio. La evaluación de cobertura directa sigue su flujo habitual. La respuesta geográfica indica `Cache-Control: no-store` y omite las coordenadas privadas del trabajador. El móvil conserva el punto de búsqueda en memoria durante el uso de la pantalla.

## Marcadores

`GET /api/servicios/mapa` aplica los mismos criterios que el listado en una sola consulta cartográfica. Devuelve `totalServicios` para el conjunto filtrado y una proyección de los servicios que tienen al menos un distrito verificable. Cada servicio incluye sus códigos distritales, el identificador público del trabajador, su foto de perfil, título, tarifa inicial, calificación cuando hay reseñas y la banda de distancia cuando se filtra por proximidad.

Las referencias se obtienen del distrito del centro registrado y de las zonas activas asignadas al servicio, dentro de los filtros territoriales solicitados. El centro carece de una relación con una zona adicional concreta. El mapa lee los puntos representativos públicos del móvil. La respuesta omite coordenadas privadas y direcciones. Se actualiza al volver a enfocar la pantalla del mapa o al refrescar.
