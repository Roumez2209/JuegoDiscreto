# S2-04 · Medallones y presentación de resultados

El retrato se dibuja con una máscara circular en coordenadas de la escena. Ambos fotogramas de una transición pasan por la misma máscara. Las expresiones conservan margen para la respiración y el movimiento hacia el cursor. Tato y Luke tienen un espacio con recorte independiente, a la derecha del círculo.

Al recibir `RoundOutcome.WON` o `RoundOutcome.LOST` para una acción recién resuelta, la mesa abre una presentación a pantalla completa. Muestra el minijuego, el personaje con su mascota, la reacción y el saldo. El importe informado por la sesión se presenta como ganancia neta, premio, entrada perdida o devolución, según corresponda. La presentación se puede cerrar con **Ver mesa** o Escape. **Volver al mapa** y Enter continúan el recorrido. Abrir una ronda ya cerrada desde el mapa muestra sus detalles.

La fanfarria retro original de victoria dura 660 ms. El efecto descendente de derrota dura 335 ms. Ambos se reproducen en el mezclador existente según el volumen configurado. El efecto de victoria tiene prioridad sobre el banco de efectos breves. El movimiento reducido utiliza una pose fija y conserva el texto y los controles.

| Archivo | Cambio |
| --- | --- |
| `core/ui/AmbientShader.java` | Máscara circular compartida para fondo y retrato. |
| `core/ui/CharacterEmotionWidget.java` | Encuadre, escala segura y espacio independiente de cada mascota. |
| `core/ui/ResultReactionOverlay.java` | Presentación central, poses de personajes y mascotas, partículas y acciones. |
| `core/ui/TableCharacterPose.java` | Poses de espera en mesa, antes de que termine la ronda. |
| `core/screens/table/TableScreen.java` | Apertura de la presentación según `RoundOutcome`, saldo, importe informado y navegación. |
| `core/audio/AudioManager.java` | Prioridades, niveles y duración del seguimiento de las dos nuevas mezclas. |
| `tools/generate_character_audio.py`, `profile_win.wav`, `profile_loss.wav` | Síntesis reproducible y WAV finales. |

## Pruebas y evidencia local

Las [capturas definitivas](REPRODUCIBILIDAD.md#capturas) incluyen ambos resultados. Se ejecutó el juego con LWJGL3 a 1920 × 1080 y 1024 × 768. Para comprobar resultados deterministas se usó una implementación de prueba de `GameApi`. Se revisaron ambos medallones, la victoria de Sexpeda con Tato y la derrota de Dr. Humo con Luke. La prueba comprueba cuándo OpenAL acepta los cues y que cerrar la presentación no vuelve a reproducirlos. También cubre DEMO, empate con devolución, retirada, error técnico y victoria con efectos silenciados.

Las tareas Gradle de dominio, core y escritorio pasaron. `domain`, las reglas y los recursos derivados privados permanecen fuera de esta modificación.
