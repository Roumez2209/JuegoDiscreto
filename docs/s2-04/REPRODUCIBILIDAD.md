# Graph Syndicate · Reproducibilidad del PR #13

## Compilar y ejecutar

Usa Java 21 o posterior y el wrapper incluido.

```sh
./gradlew clean :domain:test :core:test :lwjgl3:build
./gradlew :lwjgl3:run
java -jar lwjgl3/build/libs/GraphSyndicate-1.0.0.jar
```

El selector, los HUD y las mesas comparten `CharacterArt`. LibGDX resuelve las rutas internas desde `assets/` en el desarrollo y desde el classpath del JAR en la distribución. Para revisar una variante local se puede establecer la propiedad opcional `graphsyndicate.characterAtlas` con la ruta de su archivo `personajes.atlas` y dejar `nativo.atlas` en el mismo directorio.

## Recursos y generación

| Ubicación | Contenido |
| --- | --- |
| `assets/casino/characters/atlas/` | `personajes.atlas`, `nativo.atlas` y sus páginas PNG. Incluye personajes, mascotas, expresiones, movimientos, resultados y capas de taquilla. |
| `docs/s2-04/atlas-source/` | Manifiestos de selección y recorte, y maestros PNG de ImageGen requeridos por los empaquetadores. |
| `assets/casino/audio/` | Efectos sintetizados de navegación, personajes, mascotas y resultados. |
| `build/` | Compilación e informes de generación descartables. |

Los recursos finales ya están preparados. Para volver a empaquetarlos, instala Python 3 con Pillow y ejecuta desde la raíz:

```sh
python3 tools/prepare_character_art.py
python3 tools/prepare_native_atlas.py
```

El primer script usa `fuentes.json` y el segundo, `nativo.json`. Ambos escriben en la ruta de assets. El segundo también registra las dimensiones efectivas en `build/s2-04/dimensiones-nativas.csv`. Las fotografías de referencia quedan fuera de los insumos. El generador opcional `tools/generate_character_audio.py` reconstruye los efectos retro. La compilación limpia utiliza la pista original versionada.

## Capturas

| Equipo | Selector | Medallón | Resultado |
| --- | --- | --- | --- |
| Sexpeda y Tato | [Selector](capturas/definitivas/sexpeda-selector.png) | [Medallón](capturas/definitivas/sexpeda-medallon.png) | [Derrota](capturas/definitivas/sexpeda-derrota.png) |
| Dr. Humo y Luke | [Selector](capturas/definitivas/humo-selector.png) | [Medallón](capturas/definitivas/humo-medallon.png) | [Victoria](capturas/definitivas/humo-victoria.png) |

Las capturas son del juego de escritorio. Las pantallas de victoria y derrota emplean resultados deterministas mediante un `GameApi` de prueba.

## Validación del PR #13

La copia de prueba se exportó con `git checkout-index` e incluyó únicamente el contenido del índice. En esa copia se ejecutó `./gradlew clean :domain:test :core:test :lwjgl3:build --offline`. Pasaron **91 pruebas de dominio y 21 de core**, sin fallos. Los empaquetadores reprodujeron ambos atlas byte por byte en un directorio separado. Se verificó que el JAR contiene los dos descriptores y las 44 páginas PNG que referencian, con los mismos bytes que los assets.

El JAR se abrió con `java -jar` desde una carpeta sin assets externos. También se ejecutaron dos recorridos LWJGL3 usando ese mismo JAR y un proveedor de resultados de prueba. Se verificaron el selector, las mascotas con sus medallones, el secreto de diez clics de Luke y su efecto, la entrega inicial de 50 fichas, un único cobro de 15 fichas y el regreso al mapa. OpenAL aceptó los efectos de victoria y derrota. La prueba comprobó el escalado uniforme y las anclas tras pasar por 1920 × 1080, 1920 × 1200, 1280 × 720 y 1024 × 768, con redimensionamiento durante ambos vuelos de fichas. Los dos recorridos terminaron con la comprobación de liberación de la textura.

## Corrección del PR #14

El workflow `gradle-verification.yml` ejecuta la compilación limpia de escritorio y las pruebas de `domain` y `core` en cada pull request con Temurin 21. La validación local partió de una copia vacía exportada con `git checkout-index` y usó OpenJDK 21. Pasaron 91 pruebas de dominio y 26 de core, incluidas cinco pruebas nuevas de Tato. El JAR incluyó los dos descriptores de atlas, las 44 páginas PNG idénticas a los assets, las clases de la corrección y los siete WAV nuevos. La ejecución del workflow en GitHub queda pendiente de que se publique la actualización del PR.

Las secuencias de Tato usan una pausa corta para resolver solo la reacción correspondiente al total de clics. En orden de 1, 3, 5, 10, 15 y 20, Tato da la pata, mueve la cola, se pone alerta, saluda, baila y celebra con destellos dorados. Las animaciones combinan las poses aprobadas del atlas con movimiento y partículas. Sus WAV se reproducen con `python3 tools/generate_character_audio.py`.

El estado cosmético compartido mantiene la inactividad y la racha de derrotas. Tato consuela al tercer `LOST` consecutivo y usa reacciones distintas para las victorias de ruleta, póker, blackjack, oráculo y SLOT. Los actores y el overlay encajan cada región de mascota proporcionalmente en su espacio de dibujo.

En una ejecución LWJGL3 a 1280 × 720 desde el JAR limpio, una prueba envió las seis secuencias al actor de Tato en el selector. Verificó la reacción activa y que OpenAL aceptó el efecto correspondiente a cada una. Las reacciones de ronda se comprobaron mediante pruebas unitarias con `RoundOutcome`.

### Depuración del selector y los atlas

El selector alternaba el cuerpo HD con dos secuencias de menor resolución a partir del segundo 13. Ahora usa la selección HD y mantiene el cuerpo HD durante el reposo. Luke conserva sus poses HD en el reposo del selector y sus secretos siguen disponibles al interactuar. Las poses contextuales exclusivas se conservan en las mesas.

Se eliminaron los ocho sprites sueltos del catálogo anterior, once páginas de atlas y nueve maestros sin consumidores. El JAR contiene 26 páginas de `nativo.atlas` y siete de `personajes.atlas`, con 100 nombres de región distintos y sin nombres compartidos entre atlas. Los recursos de ejecución en `assets/casino/characters/` bajaron de 43,19 MB a 33,92 MB. La compilación limpia con Java 21 pasó 91 pruebas de dominio y 26 de core.
