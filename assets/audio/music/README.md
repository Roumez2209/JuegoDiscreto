# Música ambiental

Los cinco temas por escena se incluyen en el repositorio y en el paquete de escritorio. Se cargan por su nombre sin depender de archivos instalados junto al JAR.

| Archivo | Escena |
|---|---|
| `main.ogg` | Menú, selección de personaje y taquilla |
| `shop.ogg` | Mapa y resultados generales |
| `arcana.ogg` | Ruleta, Póker y Blackjack, incluidos sus crupieres |
| `celestial.ogg` | SLOT |
| `boss.ogg` | Oráculo |

El mezclador usa un fundido cruzado de 1,5 s al cambiar de pista. Las pantallas consecutivas que comparten tema conservan la posición.

Si no se encuentra un archivo temático, el juego busca `background.ogg` como reemplazo local y después usa el bucle original incluido, **Midnight Circuit**. El reemplazo local queda excluido de Git y del paquete de escritorio. Midnight Circuit tiene 16 compases a 120 BPM y se genera con `tools/generate_casino_audio.py` y FFmpeg.
