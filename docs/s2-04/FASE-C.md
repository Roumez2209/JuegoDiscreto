# S2-04 · Integración de personajes animados

El catálogo presenta a Sexpeda y Dr. Humo. El controlador de sesión mantiene la identidad y el estado cosmético durante la navegación. `CharacterArt` carga un atlas compartido y lo libera al cerrar el juego.

## Ejecutar

El juego carga los atlas incluidos en los assets. Consulta la [guía de compilación y regeneración](REPRODUCIBILIDAD.md).

## Cómo se conecta el flujo

- **Menú → selector → taquilla → mapa.** Confirmar asigna el personaje a la única sesión creada. El medallón tiene un espacio propio en la taquilla, el HUD del mapa y las mesas, y el panel de resultados.
- **Mesa y resultado de ronda.** El medallón se adapta al tipo de mesa. El controlador recibe el resultado aceptado de `GameApi` y registra la reacción cosmética una vez. El gesto de resultado se muestra durante 1,2 segundos en un espacio junto al contenido y se puede omitir o abandonar con la navegación normal. Victoria y derrota provienen de `RoundOutcome`.
- **Gato.** Tiene actor y control de interacción propios. Los clics se agrupan hasta que hay una pausa de 0,65 segundos. El gesto final activa su propio sonido y los intervalos de interacción limitan la repetición. Los secretos se descubren dentro del juego mediante la interacción.
- **Audio.** El banco retro se regenera con `python3 tools/generate_character_audio.py`. Los temas musicales y los controles de volumen siguen en el mezclador existente. El movimiento reducido mantiene las poses estáticas y omite partículas y desplazamientos.

El catálogo, el controlador cosmético, el selector, el medallón, el actor del gato y el presentador de resultados viven en `core`. Las pruebas del controlador cubren los umbrales de clics, el descanso y la racha cosmética de derrotas.

## Validación local

Pasaron `:domain:test`, `:core:test`, `:core:build` y `:lwjgl3:build`, con 83 pruebas de dominio y 21 de core. La validación de esta fase precede al empaquetado de los atlas dentro del JAR.

La prueba de escritorio abrió el selector a 1024 × 768 y 1280 × 720, y completó el recorrido a 1704 × 1033, el máximo obtenido de la ventana local. Verificó dos secretos avanzados del gato, un saldo inicial de 50 fichas, el saludo, la entrada al mapa, el crupier, una reacción de ruleta, la opción de omitir el gesto y la liberación de la textura al salir. La victoria de la prueba visual usó un `GameApi` de prueba que publicó `WON`; las mesas DEMO conservan sus resultados originales. La validación a 1920 × 1080 queda para la fase D.

Codex integró los recursos de ImageGen, escribió el generador de audio y ejecutó las pruebas locales.
