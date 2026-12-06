# Música ambiental

**Midnight Circuit** es el bucle original incluido. Tiene 16 compases a 120 BPM, bajo sincopado, acordes eléctricos, sintetizador y percusión estéreo. Se genera con `tools/generate_casino_audio.py` y FFmpeg.

Para cambiar la música en una prueba local, coloca tu Ogg en `assets/audio/music/background.ogg`. Ese archivo tiene prioridad y queda excluido de Git y del paquete de escritorio. Si falta o no se puede cargar, el juego reproduce **Midnight Circuit**.

## Temas locales por escena

| Archivo local | Escena |
|---|---|
| `main.ogg` | Menú y taquilla |
| `shop.ogg` | Mapa y resultados generales |
| `arcana.ogg` | Ruleta, Póker y Blackjack, incluidos sus crupieres |
| `celestial.ogg` | SLOT |
| `boss.ogg` | Oráculo |

Los cinco archivos locales quedan excluidos de Git y del paquete de escritorio. Para las pruebas con ellos, ejecuta `./gradlew :lwjgl3:run`. El cambio de tema usa un fundido cruzado de 1,5 s. Las pantallas consecutivas con el mismo tema conservan la posición.
