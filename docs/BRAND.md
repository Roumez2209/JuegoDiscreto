# Identidad visual de Graph Syndicate

![Emblema de Graph Syndicate](../assets/casino/brand/emblema.png)

El emblema principal del menú y del arranque se redibujó con ImageGen a partir de la referencia del equipo. Conserva la ficha roja, los tres palos conectados y el título dorado en dos líneas. El icono de escritorio usa la ficha roja con estrella del emblema. `tools/prepare_app_icons.py` extrae la ficha y crea los iconos.

## Propuestas

![Propuestas de izquierda a derecha, ficha, bóveda, naipes y sello](brand/propuestas.jpg)

Se seleccionó **la ficha**. El contorno granate y dorado la identifica como objeto de casino incluso después de reducirla. Su centro verde mantiene legible la estructura del mapa. La bóveda usa más detalle y oculta parte de la red. El monograma de naipes se reconoce bien como letra, pero obliga a cortar conexiones. El sello arquitectónico comunica la ambientación con más elementos y pierde contraste al reducirlo.

La ficha usa los seis vértices, en orden **Inicio, Ruleta, Póker, Blackjack, Oráculo y SLOT**. La red conserva una conexión entre vértices distintos cuando el grafo tiene una arista en cualquiera de los dos sentidos. Es una proyección visual sin orientación, pesos ni lazos. Se genera leyendo la matriz en `Graph.java`. El mapa sigue mostrando las rutas con sus reglas.

## Arte y variantes

ImageGen generó cuatro alternativas originales con píxel definido, fondo transparente, crema, verde oscuro, granate y latón. Las indicaciones se diferenciaron por motivo:

| Propuesta | Motivo de generación |
| --- | --- |
| Ficha | Ficha frontal de esmalte granate segmentado, latón envejecido y centro esmeralda disponible para el grafo |
| Bóveda | Cerradura de latón sobre sello hexagonal granate con rutas ramificadas |
| Naipes | Dos cartas Art Déco formando un monograma G con puntos de red |
| Sello | Sello de club clandestino con gema facetada, seis puntos y acentos de arquitectura |

`tools/prepare_brand.py` compuso el grafo sobre la ficha, dibujó el nombre con espaciado óptico y preparó las variantes. Los archivos del juego viven en [assets/casino/brand](../assets/casino/brand). Hay marca principal y horizontal con transparencia, composición cuadrada, isotipo, monocromo y una versión simplificada para tamaños de 64 px o menores. Los iconos PNG tienen 16, 32, 48, 64, 128, 256 y 512 px. Para reproducir el procesado se necesita Pillow, la fuente DejaVu Serif Bold y la ficha original con alfa.

## Arranque y escritorio

La presentación dura **4,45 s**. Primero aparecen partículas y vértices. Después se dibujan las conexiones, gira la ficha y aparece el nombre con la firma sonora y el crédito «by Roumez and Kamikazee». Un clic, Escape, Enter, Espacio u **Omitir** llevan a la introducción. El movimiento reducido muestra la marca fija durante 1,35 s. **Omitir introducciones** abre directamente el menú. El mismo emblema se muestra en el menú, en **Créditos** y en el resumen final.

El lanzador entrega los siete tamaños a LWJGL3. En la ventana X11 se observaron los iconos de 16, 32, 48, 64 y 128 px en `_NET_WM_ICON`. El JAR contiene todos los PNG. Se incluye un ICO para empaquetadores de Windows y un ICNS para las aplicaciones empaquetadas en macOS. En Linux, el juego se abre directamente con `java -jar lwjgl3/build/libs/GraphSyndicate-1.0.0.jar`. La ventana publica el título y la ficha roja usando los recursos del JAR. Con XWayland disponible, se usa X11 para publicar también la clase de ventana. Cada proceso del JAR crea una entrada .desktop oculta y una ficha PNG en el directorio de aplicaciones del usuario y las retira al cerrar normalmente. Un cierre forzado puede dejar esos archivos. En Windows, el proceso solicita la identidad GraphSyndicate.Game antes de abrir la ventana. El icono del archivo JAR en el explorador depende de la asociación de archivos.

`bash tools/cinematic-visual-test/run.sh` captura la presentación en `build/cinematic-captures` y comprueba el menú, créditos, la cinemática y los desenlaces. Las capturas con prefijo `marca-` permiten reconstruir el GIF de la presentación.

Con Java 21, la compilación pasó con 220 pruebas. Se capturaron 1024 × 768, 1280 × 720, 1366 × 768 y 1920 × 1080. El JAR arrancó desde un directorio sin una copia del repositorio. La revisión usó una pantalla virtual y salida de audio nula. Quedan pendientes la escucha de la mezcla y el comportamiento de la barra de tareas en otros sistemas.
