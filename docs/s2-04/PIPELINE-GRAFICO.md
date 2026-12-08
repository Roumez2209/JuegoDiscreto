# Graph Syndicate · Pipeline gráfico Full HD

## Diagnóstico anterior al cambio

| Área | Causa observada |
| --- | --- |
| Viewport y cámara | Todas las pantallas compartían un `ExtendViewport` de 1280 × 720. Ya preservaba la relación de aspecto. No había `StretchViewport` ni un framebuffer intermedio de baja resolución. `ScreenNavigator` cambia pantallas al inicio del frame y deja que LibGDX redimensione la escena nueva. |
| Taquilla | La vista arquitectónica anterior medía 600 × 330. El dueño de 128 × 104 se pintaba en 260 × 196, con factores distintos en X e Y. La hoja de cada puerta se comprimía horizontalmente hasta el 16 % al abrirse. Mostrador, lámparas y otros elementos también se dibujaban en rectángulos de proporciones prefijadas. |
| Fichas | Las regiones eran de 32 × 28 y se dibujaban como cuadrados; el rebote deformaba sus ejes en sentidos opuestos. Origen y destino eran copias de coordenadas fijas. La trayectoria dependía de la posición supuesta del HUD y del mostrador. |
| Atlas y definición | Las hojas de 4 × 4 daban poco espacio útil a cada cuerpo y pose. Se exportaban en celdas de 288 × 384 para cuerpo, 224 × 224 para expresión y 192 × 192 para Luke. El relleno transparente reducía todavía más el área visible. Nearest preservaba el píxel, con lo que hacía más evidente esa falta de detalle. |
| Composición | El selector y la pose lateral asumían una razón fija para el cuerpo. Cambiar el formato del sprite podía ensancharlo. El salón y algunos recortes de taquilla compartían una fuente de 640 × 360. |

## Diseño y ejecución

`DesignStage` usa una cámara ortográfica y un `ExtendViewport` con mundo de 1920 × 1080. Una transformación uniforme conserva las unidades lógicas de las tablas existentes. Las ventanas más altas extienden el área de composición; en formatos extremos el viewport deja márgenes antes de estirar. `ArtLayout` contiene reglas de encaje y de recorte proporcional. Los clics usan las coordenadas reales del Stage.

La taquilla conserva una escena diseñada a 16:9, con la arquitectura, las puertas, el dueño, el cristal, el mostrador, las luces y los controles en capas. Las puertas se revelan por desplazamiento dentro de su vano. El mostrador y el icono del contador suministran las anclas para el vuelo. Cada dibujo de la ficha resuelve ambos puntos a través del Stage y los transforma al espacio de la capa de vuelo. Tras redimensionar, se conserva el tiempo de la animación y se vuelven a calcular los extremos. El cobro invierte los extremos. Los montos solo se leen de la sesión y el contador alcanza el saldo publicado.

## Arte y filtrado

El atlas `nativo.atlas` aporta fondos, capas de taquilla, cuerpos, selecciones, victorias, derrotas, retratos y mascotas regenerados con ImageGen a partir del arte aprobado. Se dividieron las animaciones principales en hojas de cuatro fotogramas. `personajes.atlas` conserva las poses secundarias, los secretos y la decoración que siguen en uso. Sus regiones son distintas de las de `nativo.atlas`. El nuevo recorte conserva la proporción y nunca amplía píxeles de origen durante el empaquetado. Las páginas conservan cuatro píxeles de extrusión por borde.

Los sprites mantienen Nearest. Los fondos nuevos usan mipmaps y filtrado lineal para evitar parpadeo al reducirlos. La máscara circular del medallón sigue recortando el retrato en el shader. El resultado a pantalla completa mantiene su fondo de iluminación renderizado directamente a la resolución del framebuffer.

Los manifiestos y másteres se conservan en `docs/s2-04/atlas-source/`. Consulta la [generación de atlas](REPRODUCIBILIDAD.md).

Las fotos de referencia y los recursos derivados no se publican.

## Tamaño útil medido

Las medidas siguientes cuentan la silueta con alfa en el atlas. El CSV nativo también registra el tamaño del máster y de la celda completa.

| Recurso | Antes | Nuevo |
| --- | --- | --- |
| Cuerpo de Sexpeda | 107 × 329 | 436 × 1376 |
| Cuerpo de Dr. Humo | 114 × 329 | 415 × 1376 |
| Sexpeda, expresión neutra | 216 × 206 | 607 × 606 |
| Dr. Humo, expresión neutra | 172 × 193 | 594 × 607 |
| Sexpeda, primer fotograma de victoria | 95 × 280 | 227 × 716 |
| Tato, pose sentada | 170 × 205 | 438 × 525 |
| Luke, pose de reposo | 128 × 151 | 475 × 399 |
| Dueño de la taquilla | región de 128 × 104 | silueta de 679 × 572 |
| Mostrador | región de 216 × 48 | silueta de 898 × 195 |
| Arquitectura de taquilla | 600 × 330 | 1672 × 941 |
| Arquitectura del salón | 640 × 360 | 1672 × 941 |

ImageGen devolvió los dos fondos arquitectónicos a 1672 × 941 nativos, por debajo del objetivo orientativo de 1920 × 1080. Se conservaron a su tamaño original. La matriz 4K renderiza la composición y sus efectos a resolución nativa, con muestreo de esos fondos. Los secretos y poses secundarias del atlas anterior mantienen sus dimensiones originales.

## Capturas y verificación

La [guía de reproducibilidad](REPRODUCIBILIDAD.md) enlaza las capturas definitivas. Los marcos de la matriz fueron nativos a 1024 × 768, 1280 × 720, 1366 × 768, 1920 × 1080, 1920 × 1200, 2560 × 1440, 2560 × 1600 y 3840 × 2160. La comprobación midió la escala horizontal y vertical del mismo viewport. Los recorridos capturados incluyen 1920 × 1080 para Sexpeda, 1280 × 720 para Dr. Humo, 1920 × 1200 durante la entrega y 1024 × 768 durante el cobro. Se verificaron los extremos del vuelo contra los actores reales después de redimensionar, y el saldo de 50 al completar la entrega y 35 tras una entrada de 15.

También se ejecutó el selector, configuración, taquilla, mapa, ruleta, póker, blackjack, oráculo, SLOT y resultados en Full HD. Los resultados decisivos de las capturas se inyectaron mediante un GameApi de prueba. Los datos de mesa proceden de las mesas DEMO. Pasaron las cuatro tareas de Gradle y se conservaron los registros de 83 pruebas de dominio y 21 de core. Las comparativas usan fotogramas reales de la ejecución anterior y la actual. Los PNG se guardaron como RGB para que el visor no mezcle el alfa del framebuffer con un fondo blanco.

Codex diagnosticó la geometría, integró el atlas y ejecutó la verificación. ImageGen produjo los másteres nuevos a partir del arte de personaje aprobado. Los archivos de arte, las fotos y las capturas permanecen privados.
