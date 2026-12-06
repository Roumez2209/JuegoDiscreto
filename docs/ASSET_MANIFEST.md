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
