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
