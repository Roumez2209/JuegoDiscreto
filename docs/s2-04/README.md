# S2-04 · Menú principal y selección de personaje

Consulta la [guía de la versión definitiva](REPRODUCIBILIDAD.md). Las capturas y notas de la primera iteración se conservan como historial.

Graph Syndicate · Rama `feature/front-character-selection` · Base `acdb305`, confirmada contra `main` en GitHub.

## Navegación

```text
Menú principal → Nueva partida → Selección → Confirmar → Taquilla → Mapa
        ↑                           │
        └───────── Volver ──────────┘
```

**Nueva partida** abre la selección. Si existe una partida en memoria, primero pide permiso para reemplazarla. **Volver** conserva esa partida, que se puede recuperar con **Continuar**. La confirmación del diálogo solo abre el selector. La confirmación del personaje crea la sesión y registra la identidad cosmética en el controlador. Cualquier confirmación adicional durante la transición se descarta.

La taquilla reutiliza al dueño, el vuelo de fichas, el recibo y las puertas. El dueño saluda al personaje por su nombre. El vuelo representa el saldo inicial que devuelve `GameApi`. La taquilla lee ese valor para el recibo y el HUD lee la misma sesión en el mapa y en las mesas. El retrato del HUD sigue asociado a la sesión al volver al menú y continuar.

Menú, selección y taquilla solicitan el mismo tema musical al mezclador existente. Las tarjetas reutilizan los efectos originales `HOVER` y `SELECT`. La configuración controla los volúmenes, las partículas, el CRT y el movimiento. Con movimiento reducido, las paletas cambian de inmediato y la taquilla conserva su versión de movimiento reducido. **Omitir introducciones** conserva el acceso directo al mapa y a las mesas.

## Producción gráfica de la primera iteración

Los másteres RGBA de ImageGen están en [originales](originales/). Cada sprite y cada retrato se regeneran a partir de esos PNG con Python y Pillow. El script recorta el alfa para el cuerpo completo, aplica un encuadre fijo para cada rostro y reduce las texturas para LibGDX. La regeneración con Pillow 10.2.0 produjo los mismos SHA-256 para los ocho PNG.

El catálogo contiene cuatro identidades fijas. El marco se dibuja con Scene2D usando los colores y esquinas de cada ficha. La previsualización usa una oscilación suave en reposo y un barrido de entrada al seleccionar. El shader ambiental mezcla las paletas en tiempo real y dibuja una espiral original sobre el salón existente en el menú y como fondo del selector. Los cuatro personajes son cosméticos.

Cada petición de ImageGen usó este patrón, con fondo transparente solicitado a la herramienta.

> Original playable character for Graph Syndicate, an indie Art Deco neon casino game. [Character brief]. High contrast hand-painted 2D videogame sprite, crisp graphic silhouette, ink contours, screenprint texture, elegant exaggerated proportions. Single centered FULL BODY head-to-toe including shoes, face clearly visible for portrait cropping, isolated with real transparent alpha. Upright three-quarter view. No text, no frame, no shadow or props outside silhouette, generous padding, portrait canvas. Character [number].

| N.º | Personaje | Descripción enviada a ImageGen |
| --- | --- | --- |
| 1 | El Apostador | charismatic Latino man crimson tuxedo gold lapels flipping a poker chip |
| 2 | El Estratega | poised East Asian woman violet tailcoat cream waistcoat holding a closed notebook |
| 3 | La Sombra | enigmatic dark-skinned androgynous person black streetwear with electric blue piping and a high collar |
| 4 | El Ingeniero | stocky brown-skinned woman orange utility jacket olive green trousers emerald goggles |

`GraphSyndicateGame` es propietario del gestor de texturas y del mezclador. `CharacterArt` carga los ocho PNG mediante `AssetManager` y los libera al cerrar. `ScreenNavigator` crea y destruye cada escenario. Las pantallas toman prestados la piel, el lote de dibujo, las texturas y el audio compartidos.

## Participación de IA

Ricardo Cepeda figura como supervisor del encargo. Codex ejecutó la implementación, escribió la documentación, preparó las texturas, generó las pruebas de interacción y revisó las capturas. ImageGen creó los cuatro másteres originales según las descripciones anteriores. Las capturas de validación proceden del framebuffer del juego ejecutado con LWJGL3.

## Validación

Gradle ejecutó las cuatro tareas juntas con `--offline --rerun-tasks`. Resultado global `BUILD SUCCESSFUL`.

| Tarea | Resultado |
| --- | --- |
| `./gradlew :domain:test` | 83 pruebas aprobadas |
| `./gradlew :core:test` | 17 pruebas aprobadas |
| `./gradlew :core:build` | Correcto |
| `./gradlew :lwjgl3:build` | Correcto, JAR y distribuciones de escritorio generados |

La prueba de escritorio usó la configuración del lanzador LWJGL3. La automatización envió clics y eventos de ratón al escenario real, comprobó las pantallas y los valores publicados, y guardó los fotogramas del juego en PNG. La inspección de las capturas confirmó la composición a 1280 × 720 y 1024 × 768.

- [Menú principal](capturas/01-menu.png). Se abrieron Configuración y Nueva partida. También se probó el botón Salir y el cierre de los recursos.
- [El Apostador](capturas/09-seleccion-apostador.png), [El Estratega](capturas/04-seleccion-estratega.png), [La Sombra](capturas/03-seleccion-sombra-1024x768.png) y [El Ingeniero](capturas/02-seleccion-ingeniero.png). Se recorrieron las cuatro tarjetas y se verificaron sus nombres y descripciones, el regreso al menú, el redimensionamiento y los controles de movimiento reducido y CRT.
- [Saludo del dueño](capturas/05-saludo-taquilla.png), [entrega de fichas](capturas/06-vuelo-de-fichas.png) y [recibo de 50 fichas](capturas/07-taquilla-saldo.png). Dos clics de confirmación crearon una sola sesión. El saldo publicado por la sesión siguió siendo 50 al terminar la entrega.
- [Mapa con retrato en el HUD](capturas/08-mapa.png). Se volvió al menú, se canceló el reemplazo desde el selector y se continuó la sesión original con el mismo retrato y saldo.
- **Audio y liberación.** Durante la validación inicial de S2-04, el JAR cargó `midnight-circuit.ogg` desde el paquete. La distribución limpia actual conserva Midnight Circuit. Se comprobó que la música estaba activa y conservó el mismo reproductor al ir del menú al selector. El mezclador aceptó el efecto de selección con el sonido habilitado y lo suprimió al silenciar efectos. Al salir se verificó la liberación de la textura compartida del retrato.
