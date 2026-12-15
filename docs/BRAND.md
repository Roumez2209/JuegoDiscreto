# Identidad visual de Graph Syndicate

![Marca horizontal](../assets/casino/brand/horizontal.png)

## Propuestas

![Propuestas de izquierda a derecha, ficha, bóveda, naipes y sello](brand/propuestas.jpg)

Se seleccionó **la ficha**. El contorno granate y dorado la identifica como objeto de casino incluso después de reducirla. Su centro verde mantiene legible la estructura del mapa. La bóveda usa más detalle y oculta parte de la red. El monograma de naipes se reconoce bien como letra, pero obliga a cortar conexiones. El sello arquitectónico comunica la ambientación con más elementos y pierde contraste al reducirlo.

La ficha usa los seis vértices, en orden **Inicio, Ruleta, Póker, Blackjack, Oráculo y SLOT**. La red conserva una conexión entre vértices distintos cuando el grafo tiene una arista en cualquiera de los dos sentidos. Es una proyección visual sin orientación, pesos ni lazos. Se genera leyendo la matriz en `Graph.java`. El mapa sigue mostrando las rutas con sus reglas.

## Arte y variantes

La revisión de la marca utiliza dos imágenes originales generadas con ImageGen. La ficha frontal tiene biseles Art Déco y esmalte granate y esmeralda. La sala usa cortinas de terciopelo, luz ámbar y un centro oscuro que deja espacio para el emblema. El generador de variantes conserva la textura del esmalte y dibuja el grafo como canales de latón con seis vértices facetados de granate.

ImageGen generó cuatro alternativas originales con píxel definido, fondo transparente, crema, verde oscuro, granate y latón. Las indicaciones se diferenciaron por motivo:

| Propuesta | Motivo de generación |
| --- | --- |
| Ficha | Ficha frontal de esmalte granate segmentado, latón envejecido y centro esmeralda disponible para el grafo |
| Bóveda | Cerradura de latón sobre sello hexagonal granate con rutas ramificadas |
| Naipes | Dos cartas Art Déco formando un monograma G con puntos de red |
| Sello | Sello de club clandestino con gema facetada, seis puntos y acentos de arquitectura |

`tools/prepare_brand.py` compuso el grafo sobre la ficha, dibujó el nombre con espaciado óptico y preparó las variantes. Los archivos del juego viven en [assets/casino/brand](../assets/casino/brand). Hay marca principal y horizontal con transparencia, composición cuadrada, isotipo, monocromo y una versión simplificada para tamaños de 64 px o menores. Los iconos PNG tienen 16, 32, 48, 64, 128, 256 y 512 px. Para reproducir el procesado se necesita Pillow, la fuente DejaVu Serif Bold y la ficha original con alfa.

## Arranque y escritorio

La presentación dura **4,45 s**. Primero aparecen partículas y vértices mientras se ilumina la sala. Después se dibujan las conexiones, gira la ficha y aparece el nombre con la firma sonora. Un clic, Escape, Enter, Espacio u **Omitir** llevan a la introducción. El movimiento reducido muestra la marca fija durante 1,35 s. **Omitir introducciones** abre directamente el menú. El menú también ofrece **Créditos** y el resumen final usa la marca horizontal.

El lanzador entrega los siete tamaños a LWJGL3. En la ventana X11 se observaron los iconos de 16, 32, 48, 64 y 128 px en `_NET_WM_ICON`. El JAR contiene todos los PNG. Se incluye un ICO para empaquetadores de Windows y un ICNS para las aplicaciones empaquetadas en macOS. En Linux, un lanzador `.desktop` puede usar `Icon=/ruta/instalada/icon-256.png` y `Exec=java -jar /ruta/instalada/GraphSyndicate-1.0.0.jar`. El icono que muestra el explorador para un archivo JAR depende de su asociación de archivos.

`bash tools/cinematic-visual-test/run.sh` captura la presentación en `build/cinematic-captures` y comprueba el menú, créditos, la cinemática y los desenlaces. Las capturas con prefijo `marca-` permiten reconstruir el GIF de la presentación.

Con Java 21, la compilación pasó con 220 pruebas. Se capturaron 1024 × 768, 1280 × 720, 1366 × 768 y 1920 × 1080. El JAR arrancó desde un directorio sin una copia del repositorio. La revisión usó una pantalla virtual y salida de audio nula. Quedan pendientes la escucha de la mezcla y el comportamiento de la barra de tareas en otros sistemas.
