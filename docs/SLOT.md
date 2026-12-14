# Tragamonedas

```bash
./gradlew lwjgl3:run -PdebugTable=SLOT -Pseed=6
```

El acceso de desarrollo activa el bonus al liquidar una ronda real de Ruleta. En una partida normal hay un 20 % de probabilidad de activar el bonus después de liquidar cada ronda de Ruleta, Póker o Blackjack, incluso si la ronda se pierde. Después de cada bonus se completa una ronda principal sin posibilidad de SLOT antes de volver a sortearlo. La entrada a SLOT es gratuita y solo admite un giro. Al terminar, la sesión vuelve a la mesa de origen y la pantalla presenta el resultado antes de regresar al mapa. El mapa conserva las rutas originales.

Cada rodillo elige uno de cinco símbolos con la misma probabilidad. Las 125 ternas ordenadas tienen 5 triples, 60 pares exactos y 60 combinaciones sin coincidencias.

Los rodillos se detienen uno por uno a los 2,40, 3,55 y 5,25 segundos. Cada parada enciende el borde del gabinete y marca el rodillo fijo. En el último tramo, las luces aceleran y el gabinete avisa si los dos primeros símbolos coinciden. Sus tiras son decorativas. La posición final y el premio salen del resultado de la sesión. La opción de movimiento reducido muestra directamente la combinación final. Los premios siguen siendo 15 fichas por un par y 60 por tres símbolos iguales. El botón **Premios** muestra ambas combinaciones con los sprites.

El giro tiene un motor con tres pulsos, golpes individuales y un redoble para el último rodillo. El jackpot reproduce una fanfarria y mantiene el resultado visible ocho segundos. Un cartel grande ocupa el centro de la pantalla, con luces multicolor, destellos y confeti en varias oleadas. El movimiento reducido muestra el premio de inmediato y conserva la fanfarria con luces fijas.

## Capturas del juego

Las capturas salen del framebuffer de LWJGL3. Los archivos WebP mantienen la resolución de la ventana. Se probaron los dos perfiles disponibles, Sexpeda con Tato y Dr. Humo con Luke.

| Resolución | Reposo | Giro | Sin premio | Premio | Jackpot | Tabla |
| --- | --- | --- | --- | --- | --- | --- |
| 1024 × 768 | [Ver](capturas/slot/1024x768/reposo.webp) | [Ver](capturas/slot/1024x768/girando.webp) | [Ver](capturas/slot/1024x768/sin-premio.webp) | [Ver](capturas/slot/1024x768/premio.webp) | [Ver](capturas/slot/1024x768/jackpot.webp) | [Ver](capturas/slot/1024x768/tabla-de-premios.webp) |
| 1280 × 720 | [Ver](capturas/slot/1280x720/reposo.webp) | [Ver](capturas/slot/1280x720/girando.webp) | [Ver](capturas/slot/1280x720/sin-premio.webp) | [Ver](capturas/slot/1280x720/premio.webp) | [Ver](capturas/slot/1280x720/jackpot.webp) | [Ver](capturas/slot/1280x720/tabla-de-premios.webp) |
| 1366 × 768 | [Ver](capturas/slot/1366x768/reposo.webp) | [Ver](capturas/slot/1366x768/girando.webp) | [Ver](capturas/slot/1366x768/sin-premio.webp) | [Ver](capturas/slot/1366x768/premio.webp) | [Ver](capturas/slot/1366x768/jackpot.webp) | [Ver](capturas/slot/1366x768/tabla-de-premios.webp) |
| 1920 × 1080 | [Ver](capturas/slot/1920x1080/reposo.webp) | [Ver](capturas/slot/1920x1080/girando.webp) | [Ver](capturas/slot/1920x1080/sin-premio.webp) | [Ver](capturas/slot/1920x1080/premio.webp) | [Ver](capturas/slot/1920x1080/jackpot.webp) | [Ver](capturas/slot/1920x1080/tabla-de-premios.webp) |
| 2048 × 1152 | [Ver](capturas/slot/2048x1152/reposo.webp) | [Ver](capturas/slot/2048x1152/girando.webp) | [Ver](capturas/slot/2048x1152/sin-premio.webp) | [Ver](capturas/slot/2048x1152/premio.webp) | [Ver](capturas/slot/2048x1152/jackpot.webp) | [Ver](capturas/slot/2048x1152/tabla-de-premios.webp) |
| 2560 × 1600 | [Ver](capturas/slot/2560x1600/reposo.webp) | [Ver](capturas/slot/2560x1600/girando.webp) | [Ver](capturas/slot/2560x1600/sin-premio.webp) | [Ver](capturas/slot/2560x1600/premio.webp) | [Ver](capturas/slot/2560x1600/jackpot.webp) | [Ver](capturas/slot/2560x1600/tabla-de-premios.webp) |

[Palanca accionada](capturas/slot/1366x768/palanca.webp). Los recortes individuales de los rodillos a 1366 × 768 muestran el [siete](capturas/slot/simbolos/siete.webp), [placa BAR](capturas/slot/simbolos/bar.webp), [cerezas](capturas/slot/simbolos/cerezas.webp), [estrella](capturas/slot/simbolos/estrella.webp) y [campana](capturas/slot/simbolos/campana.webp).

Reproduce las capturas PNG con `bash tools/slot-visual-test/run.sh` desde una sesión gráfica con OpenGL y un área de al menos 2560 × 1600. Se guardan en `build/slot-captures`. La herramienta usa las semillas 0, 5 y 6, acciona tanto la palanca como el botón, comprueba los límites de los controles y verifica la liquidación única y el regreso automático.

## Recursos gráficos

Los sprites RGBA de 128 × 128 y las texturas del gabinete viven en [assets/casino/slot](../assets/casino/slot). El juego los carga con filtrado Nearest. El gabinete, las lámparas, los detalles de latón y las partículas se produjeron en una cuadrícula de píxeles. Los cinco símbolos se generaron con ImageGen, se encuadraron en el mismo lienzo y conservan el canal alfa original.

Instrucción común de ImageGen · «Original isolated sprite for a richly shaded late-1990s retro casino video game, crisp true pixel art, chunky coherent 32-bit arcade pixel clusters with no smoothing, solid dark plum outline, vivid saturated highlights, brass and burgundy antique casino palette. Frontal centered readable silhouette, fills 75 percent of square with empty margins. Transparent alpha background, no surrounding elements or cast shadow, one single icon.»

| Sprite | Sujeto añadido a la instrucción |
| --- | --- |
| Estrella | Golden five pointed STAR, warm bronze shadow facets and creamy highlights |
| Cerezas | Pair of glossy crimson cherries on connected green stems with a bright leaf |
| Siete | Large bold red numeral 7 with beveled gold rim and plum shadow |
| Placa BAR | Obsidian rectangular black enamel badge with gilt bevels and legible block ivory pixel lettering BAR |
| Campana | Antique golden bell with glint on rim, visible copper clapper and three-quarter depth |
