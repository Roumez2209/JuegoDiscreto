# S2-04 · HUD emocional y composición Full HD

La referencia de producción es 1920 × 1080. La interfaz conserva las unidades lógicas de Scene2D y usa un viewport uniforme con extensión acotada. Los recursos y los tamaños de los actores se eligen por su lectura a tamaño de pantalla. A 1024 × 768, el espacio vertical adicional se usa para el selector, el medallón y la zona de juego. El menú se centra en esa proporción y el panel de rutas puede desplazarse sin mover el retrato.

## Composición

- El saldo, la racha y la información del juego tienen una franja superior común. El medallón usa un soporte propio en la parte inferior de las rutas del mapa y en la columna lateral de las mesas. La animación corporal y el botón para omitir el gesto se alojan en esa misma columna.
- En la taquilla y los crupieres, el medallón queda debajo del saldo en el lateral derecho. En los resultados de partida, se integra dentro del panel.
- Tato y Luke tienen nombre, espacio y actores propios. Tato se asoma, mueve la cola, descansa y responde a la expresión de Sexpeda. Luke conserva sus interacciones y secretos.
- Las transiciones de expresión mantienen la respiración, la breve mirada al cursor y los destellos. El movimiento reducido mantiene las poses estáticas. El medallón y su acompañante conservan proporciones sin ocupar el área de los botones.

## Arte local

El atlas se prepara con retratos principales de 368 × 368, expresiones de 224 × 224, cuerpos de 288 × 384, Luke en celdas de 192 × 192 y Tato en celdas de 224 × 224. Los archivos se recortan de los másteres con alfa y el atlas conserva `Nearest`. El redimensionado aprovecha los píxeles de los másteres originales y no añade detalle inventado a los fotogramas existentes.

ImageGen creó las poses de Tato a partir de la foto privada facilitada y la lámina de Luke como referencia de estilo. La foto queda fuera del repositorio. El máster de Tato forma parte de los [insumos de los atlas](REPRODUCIBILIDAD.md).

El lanzador intenta iniciar a 1920 × 1080 y adapta la ventana inicial al monitor. Para el atlas externo, consulta la [guía de integración](FASE-C.md).

## Validación

Se corrió el juego con LWJGL3 y el atlas externo a 1920 × 1080, 1280 × 720 y 1024 × 768. El recorrido Full HD verificó menú, configuración, selección, taquilla, mapa, los cinco minijuegos y resultados. Las resoluciones reducidas verificaron el flujo, la adaptación del medallón y los gestos en ruleta y póker. Las capturas de victoria y derrota usaron resultados de prueba aplicados a las vistas de las mesas DEMO. No se modificó el dominio.

La comprobación del tamaño y los límites del medallón detectó que los controles de ruta necesitaban una fila fija. Se ajustó su posición y se redujo la altura de la animación corporal en mesas 16:9 para reservar espacio al retrato. Los cuatro recorridos se completaron después de esos ajustes.

Las [capturas definitivas de los medallones](REPRODUCIBILIDAD.md#capturas) acompañan la documentación. Las cuatro tareas Gradle terminaron correctamente, con 83 pruebas de dominio y 21 de core.
