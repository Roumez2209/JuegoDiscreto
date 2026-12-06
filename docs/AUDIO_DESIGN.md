# Diseño sonoro

## Banco de efectos

Los WAV de `assets/casino/audio/` son PCM mono de 16 bits a 22 050 Hz. El [generador procedural](../tools/generate_casino_audio.py) crea los nuevos sonidos con modos resonantes, frecuencias moduladas, envolventes cortas, ruido filtrado y una reflexión de sala. También regenera el bucle ambiental original. Ningún SFX proviene de otro juego.

| Evento | Efecto |
|---|---|
| Acción aceptada de ruleta | Clic metálico y confirmación con impacto grave |
| Transferencia | Choques físicos, sonido de retirada durante el cobro y tonos de recepción |
| Revelado de ruleta | Impulso mecánico, golpes de bola y acento breve al terminar |
| Saldo | Pulso digital al cambiar el valor dibujado del contador |
| Resultados | Acordes ascendentes y destellos metálicos para una victoria con ganancia. Motivo descendente para pérdida y motivo neutro para devolución |
| Navegación | Clics breves, sonidos de apertura y cierre de diálogos, y aviso diferenciado para operaciones rechazadas |

## Implementación

`AudioManager` conserva `Sound` para los efectos cortos y `Music` para el streaming. Mantiene la música por escena, los fundidos cruzados y la atenuación existente. El banco pequeño se carga una vez y se libera con el juego. El mezclador limita los efectos a cinco voces en total y dos del mismo tipo. Si hace falta liberar una voz, da preferencia a los resultados y errores sobre los sonidos de menor prioridad. Ajusta la ganancia conjunta según el margen reservado a la música. La variación de tono es moderada y se aplica al activar cada efecto. El silencio independiente de música y efectos y los tres niveles de volumen se conservan con LibGDX Preferences.

`RouletteReveal` recibe una acción ya resuelta y dibuja una secuencia de presentación. La posición angular de la bola disminuye su velocidad progresivamente. El sonido usa el cruce de la bola por marcas de esa misma trayectoria, con tono ligado a la velocidad y panorámica ligada a la posición. Se dibuja y se sonoriza el movimiento, mientras `GameApi` conserva la autoridad sobre resultado y saldo. El frontend omite la animación con movimiento reducido y conserva el acento final. Volver al mapa durante el revelado interrumpe solamente la presentación.

La ruleta actual ofrece acciones directas por color. El clic metálico acompaña la acción aceptada y la retirada de fichas acompaña el cobro visible. La demostración carece de un selector de denominaciones y una bandeja de apuestas independiente.

## Validación

Gradle ejecutó `:domain:test`, `:core:test`, `:core:build`, `:lwjgl3:build` y `build`. La prueba de la trayectoria comprueba que la bola recorre progresivamente menos ángulo en intervalos iguales y se detiene al final.

En LWJGL3 se inició una sesión, se entró a Ruleta y se confirmó una acción de color. El mezclador reprodujo confirmación, impulso, golpes de bola, acento final, devolución y pulso del saldo. Se comprobó que el resultado de demostración restauró las 50 fichas sin activar la fanfarria. El silencio de efectos bloqueó la señal de error y desactivarlo restauró su reproducción.
