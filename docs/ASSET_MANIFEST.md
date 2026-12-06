# Inventario gráfico de Graph Syndicate

Los recursos gráficos son originales. Codex generó las ilustraciones con ImageGen, revisó el alfa y las siluetas y preparó los archivos de producción. La referencia aprobada se usó para decidir la composición y la paleta. Las imágenes de Balatro y el tríptico de aprobación no se incluyen en el juego.

| Recurso | Archivo o regiones | Preparación |
|---|---|---|
| Logotipo | `casino.atlas` → `logo` | 288 × 160, con margen transparente para la proporción del título |
| Salón | `salon.png` | Fondo opaco, 640 × 360, cámara ambiental con partículas independientes |
| Tapete | `felt` | Baldosa de 128 × 128, espejada en ambos ejes para unir los bordes |
| Inicio y mesas | `start`, `roulette`, `poker`, `blackjack`, `oracle`, `slot` | Seis recortes transparentes de 64 × 64, en crema, rojo y oro, morado, esmeralda, azul y naranja respectivamente |
| Fichas | `chip-stack`, `chip`, `window-icon.png` | Pila de 64 × 64 para decoración, ficha de HUD de 32 × 32 reutilizada como icono de ventana |
| Cartas | `card-face`, `card-back` | 80 × 112 dentro de una base de 128 px. El valor se dibuja en Scene2D |
| HUD | `chip`, `streak`, `lock` | 32 × 32 por icono, con margen transparente |
| Marcos y selección | `corner`, `selection` | 64 × 64 con alfa. La esquina se refleja para los cuatro lados de la mesa |
| Botones | `button` | Esmalte granate de 128 × 28, usado como NinePatch con tintes y desplazamiento de pulsación |
| Fuente | `pixel*.fnt`, `pixel*.png` | X.Org Misc Fixed 10x20 y 9x15 Bold, dominio público. Latin-1 y glifos adicionales en fuente bitmap |

Todos los archivos están en `assets/casino`. El atlas y el fondo se cargan con `Nearest`. Se recortó cada celda de las láminas, se normalizó el alfa y se prepararon los tamaños del atlas con muestreo por vecino más próximo. Se conservó la proporción de los iconos. La tipografía se convirtió desde los archivos Unicode `10x20.pcf.gz` y `9x15B.pcf.gz`. Los trazos finos del cuerpo se reforzaron para conservar la lectura a escala reducida. La variante en negrita conserva tres trazos separados en ≡. Incluye tildes, ñ, diéresis, signos españoles, palos, flechas y los operadores `¬ ∧ ∨ ≡`.

La atribución de la fuente se distribuye junto al recurso. La declaración original de X.Org para `font-misc-misc` indica dominio público. [Distribución de fuentes X.Org](https://xorg.freedesktop.org/releases/individual/font/)

## Prompts de producción

Cada generación recibió este prefijo:

> Original Graph Syndicate game production asset. Crisp deliberate retro pixel art, hard pixel steps, aged brass, cream highlights, black-blue shadows, restrained dithering, no copied game assets, no soft blur or antialiasing.

| Generación | Texto añadido al prefijo |
|---|---|
| Logotipo | Isolated wide logotype reading exactly GRAPH SYNDICATE, two stacked lines, bold pixel slab lettering in rich brass and cream, above lettering an integrated graph of three suit nodes and a central casino chip, slender stepped Deco plaque below, dark navy shadow. Fill canvas with small safe margins, no other text. |
| Salón | Wide 16:9 background environment only, no UI and no text. View into clandestine casino from a dark antechamber. Left 42 percent very dark black-blue with subtle wallpaper and near-empty for logo and menu; on right richly layered pixel architecture, warm brass lamps, garnet velvet curtains, a bottle-green felt oval table and red cream casino chips. Black-blue outer edges, tiny embers of amber light, strong near/far depth. |
| Tapete | Perfectly seamless uniformly lit square tile of deep bottle green casino felt, intentionally subtle tiny pixel grain with very sparse dark teal stitched four-dot marks, muted low contrast, no central motif or gradient, no lines or border. Entire canvas pure texture. |
| Vértices | Production sprite sheet EXACTLY 3 columns by 2 rows, equal cells, each sprite completely isolated with very generous transparent padding and centered exactly. Six icons distinct silhouettes, no enclosing universal circle, no labels. Top left cream arched entrance door, top center red-gold roulette wheel, top right purple fan of playing cards with abstract suit. Bottom left emerald blackjack 21 card pairing, bottom center cobalt iris crystal with rays (Oracle), bottom right orange gold three-reel slot machine. Each occupies about 62 percent of its cell width and height, no details outside cell. |
| Fichas | Three-quarter view isolated single casino chip stack, scarlet and cream edge blocks with aged brass ring, stepped pixels, small silhouette, no text. Centered, safe space. |
| Cartas | Sprite sheet EXACTLY 2 columns and 1 row on transparent background with generous gaps. Left blank cream playing card face with tiny aged edge, center empty for dynamic typography. Right garnet playing card back with gold circuit graph and cream double line border. Both perfectly straight front facing same vertical size, centered in each cell. |
| HUD | Exactly 3 columns and 1 row evenly spaced isolated icon sprites, center in each cell with generous transparent gutters. Left circular scarlet cream single casino chip, middle stepped amber flame for streak, right cream padlock. Simple legible silhouettes, each 60 percent of cell. |
| Marcos y selección | Exactly 2 columns and 1 row sprite sheet on transparency. First cell contains isolated top-left right-angle stepped brass deco corner ornament with fine filigree, second cell contains isolated golden four-point angular compass selection marker. Center both items with wide gutters. |
| Botón | Isolated wide thin arcade game button, straight on, long flat garnet enamel center fully blank for text, single stepped aged brass edge with clipped pixel corners, deep black-blue drop shadow. No lettering no emblem, symmetric and flat center texture, fill canvas horizontally. Transparent outside. |

## Taquilla y respuesta audiovisual

Codex integró esta iteración y dirigió las ocho generaciones de ImageGen. Los gráficos se revisaron, recortaron por celda y se exportaron con muestreo por vecino más próximo. Se corrigió el alfa en los bordes, con semitransparencia reservada para los reflejos. La escena se compone con actores y capas de `taquilla.atlas`, que filtra con `Nearest`.

| Generación | Regiones y especificación de producción |
|---|---|
| Arquitectura frontal | `booth`, 600 × 330. Vestíbulo simétrico con tres aperturas, cortinas, vitrales, mármol esmeralda y luces ámbar. La imagen deja libres la ventanilla y las entradas |
| Puerta | `door-leaf`, 72 × 128. Hoja carmesí con paneles tapizados, latón y cristal verde. Se refleja en la puerta derecha |
| Mostrador | `counter`, 216 × 48. Fachada horizontal de madera con latón y esmalte esmeralda |
| Reparto | Seis retratos de 128 × 104. `owner` y `dealer-{roulette,poker,blackjack,oracle,slot}`. Siluetas y colores propios por mesa |
| Animación del dueño | `owner-show` y `owner-deal`, 128 × 104. ImageGen utilizó el primer retrato como referencia para levantar y depositar una ficha. El saludo usa el retrato inicial |
| Mano y destello | `hand` (56 × 44), `gold-spark` (48 × 48). Guante articulado para el cobro y destello separado para fichas y partículas |
| Accesorios | `sign`, `glass`, `lamp`. Placa sin texto de 128 × 48, brillo diagonal de 128 × 64 y lámpara de 36 × 48 |
| Fichas | `chip-red`, `chip-blue`, `chip-green`. 32 × 28, con margen transparente. Se usan tanto en el mostrador como en el vuelo |

La cortina base forma parte del vestíbulo. Las puertas, personajes, arquitectura, reflejos, fuente de luz, texto y fichas se dibujan por separado. Los mensajes, saldos y nombres de mesa se componen en tiempo real. El audio en `assets/casino/audio` se generó con [el sintetizador del proyecto](../tools/generate_casino_audio.py), en PCM WAV mono de 16 bits a 22 050 Hz. Las envolventes, acordes y golpes son propios del proyecto. La música forma un bucle de cuatro compases. El motor transpone el timbre de ficha para formar la frase ascendente.

### Prompts de taquilla

Las siete primeras llamadas de ImageGen compartieron este prefijo:

> Original retro indie casino game production pixel art sprite. Bold clean pixel clusters, strong silhouette, 320x180 logical pixel density, warm gold, scarlet, electric blue, emerald and violet accents, near-black shading. No copyrighted references, no UI labels or typography.

| Elemento | Instrucción de la llamada |
|---|---|
| Vestíbulo | A lavish underground casino ticket lobby architecture, wide 16:9 full bleed environment backdrop. Frontal perfectly symmetrical composition, a large flat empty dark central ticket window opening between x 36 and 64 percent from y 28 to 62 percent, two dark rectangular door openings on both sides at x 12–30 and x 70–88 percent, y 35–83 percent. Burgundy curtains and amber sconces, emerald wall panels, cream filigree, space for independently layered portrait, counter and moving doors. Center dark. No doors, people, or desk in this backdrop. |
| Puerta | One separate straight front-facing closed casino wooden door leaf, vertical portrait sprite, decorated with red velvet, saturated gold deco brass trim and emerald glass, large clean door shape no surrounding architecture. Edge-to-edge object with transparent margins. Mirrored for left and right sides in engine. |
| Mostrador | One separate long wide front-facing ticket counter lower facade and countertop, isolated with real alpha. Warm chestnut, ornate golden brass and a thin emerald inlay, deep beveled shadows. No items on top, no characters or text, shallow counter front. |
| Personajes | Production game sprite sheet exact 3 columns x 2 rows, six isolated upper body portraits facing camera, all centered in their cells with wide alpha gutters, waist-up no labels. Top left charismatic middle-aged casino owner in garnet dinner jacket and round gold glasses, greeting raised hand. Top center vivid scarlet roulette croupier with curly dark hair. Top right lilac poker croupier in violet suit with smart bob. Bottom left emerald blackjack croupier with slick dark suit and gold visor. Bottom middle a deep-blue oracle in embroidered hood with bright blue eyes. Bottom right orange-gold slot mechanic, goggles and playful smile. All visibly different silhouettes, similar chest-up framing, hands visible, no podium. |
| Mano y destello | Exact 2 columns by 1 row production effect sprite sheet, two transparent isolated sprites with equal cells and big gutters. Left, gloved hand and red tux sleeve reaching towards camera palm up, intended as overlay for casino owner, no body. Right, gold magical four-arm starburst with small detached pixel sparks, for a bright casino chip effect. No text. |
| Accesorios | Exact 3 columns by 1 row on real alpha. Left: gold outlined luminous ticket booth plaque with rows of warm bulbs, empty red center. Middle: almost completely transparent blue-white diagonal reflected short glints only for window glass, alpha frame edges. Right: one isolated warm golden art deco lamp with a rich amber shade. Strict separate cells. |
| Fichas | Exact 3 columns 1 row on alpha, three separate casino chip sprites seen from a slightly elevated frontal angle, centered with large gutters. One vibrant carmine-and-cream chip, one electric-blue and gold chip, one emerald and cream chip, identical scale, thick outlines. Each distinct solid color. No numbers text or pile. |

La llamada de los fotogramas tomó la lámina de personajes como referencia.

> Create a NEW 2-column by 1-row production transparent sprite sheet for a retro pixel art casino game. The supplied sheet is style/character reference only. Render ONLY its top-left owner (garnet tux with gold stripes, brown moustache, swept back brown hair, round glasses), two waist-up sprite frames with matching silhouette location, head size and position. Left frame: owner smiling, lifting a single brightly colored casino chip in a gloved hand towards the player. Right frame: he leans down, setting that chip on a counter not shown, extended hand at waist height, closed mouth concentrating. True transparent alpha outside silhouettes, center each frame within its half, with safe margins. Crisp small pixel clusters, no typography, no second character, no shadows outside the sprites.
