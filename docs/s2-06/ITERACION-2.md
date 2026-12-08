# S2-06 · Pulido de Ruleta y Configuración

## Auditoría y diseño

La rama `feature/front-roulette` partió de `ed0c772` con el índice y el árbol limpios. El mockup de mesa terminada guió la distribución de botones y del panel inferior. Las comparaciones de Configuración se capturaron ejecutando la base y la versión corregida en la misma pantalla X11.

La montura de los personajes de Ruleta pasó de 108 a 157 unidades de alto. El diámetro útil del retrato pasó de 69 a 118 unidades, aproximadamente un 71 %. Tato y Luke ganaron espacio proporcional en la franja inferior. Se conservan los atlas de alta resolución, los montajes emocionales y los clics. La presentación de resultado ajusta el cuerpo completo y la mascota al espacio disponible y reserva una columna para estado y acciones.

Ruleta usa la variante de HUD del mapa. La posición, el estado de la sesión y la fase comparten una estructura. Saldo y racha quedan alineados. Las cifras del anillo se dibujan con una fuente más compacta y un radio mayor. El orden y la geometría de los 37 casilleros conservan la correspondencia con la bola. En el mapa se conservan seis vértices, 19 aristas y cuatro bucles. Su aviso de entrada tiene relleno vertical y sustituye temporalmente la leyenda. El cargo y el saldo confirmado se muestran juntos cuando la sesión acepta la entrada.

## Repetir Ruleta

`MapTravel.repeatOption()` consulta la sesión en `FINISHED` y localiza el destino que coincide con la ubicación. `ReplayControl` muestra el peso publicado y traduce el motivo cuando la opción está deshabilitada. Si falta una opción, el control deshabilitado indica que la repetición no está disponible. Se monta el mismo tipo de control en la mesa y en el overlay.

El botón envía una solicitud a través del mismo `MapTravel` que utiliza el mapa. Este conserva los snapshots anterior y posterior y el bloqueo una vez aceptado el movimiento. `TableScreen` entrega los snapshots a `openAcceptedTable()`. El crupier representa el cargo y el navegador abre una nueva pantalla en `READY`. La opción **Omitir introducciones** conserva el comportamiento existente. La mesa inicia la ronda mediante `SessionController.enterRound()`. Pulsar **Ver mesa** solo cierra el overlay. Volver al mapa conserva la sesión. El frontend no cobra la entrada ni liquida premios.

## Configuración

El diálogo anterior empaquetaba todas las filas y dejaba activo `Window.keepWithinStage()`. Esa rutina compara la posición de la cámara, expresada en unidades del mundo, con el tamaño que `DesignStage` expone en unidades de composición. En la versión anterior se reprodujo el recorte superior en X11. `ViewportDialog` realiza el centrado y los límites únicamente en unidades de composición una vez empaquetado el contenido. Repite el ajuste al cambiar el tamaño visible. `ConfirmDialog` comparte ese comportamiento para las confirmaciones del menú y de abandono.

Configuración separa **Audio** y **Gráficos y accesibilidad**. El cuerpo queda dentro de un `ScrollPane` vertical limitado por la altura disponible. El título y **Cerrar** quedan fijos. Los tamaños comprobados permiten mostrar las filas sin desplazamiento adicional. El diálogo conserva la modalidad de Scene2D, el fondo oscurecido, los cuatro sliders y las seis opciones, y guarda los cambios al cerrar.

## Inventario

| Grupo | Archivos |
| --- | --- |
| Admisión, mapa y rueda | `MapTravel.java`, `MapScreen.java`, `MapDestinationPanel.java`, `TableScreen.java`, `RouletteRoundRenderer.java`, `RouletteReveal.java` |
| Presentación y diálogos | `AvDialog.java`, `ConfirmDialog.java`, `MessageBanner.java`, `ResultReactionOverlay.java`, `StreakIndicator.java` |
| Nuevos | `ReplayControl.java`, `ViewportDialog.java`, `RouletteReplayTest.java`, este informe y `capturas/iteracion-2/` |
| Modificado en documentación | `docs/s2-06/README.md` |

## Reproducir

```bash
./gradlew clean :domain:test :core:test :lwjgl3:build --console=plain
./gradlew :lwjgl3:run
git status --untracked-files=all
git ls-files --others --exclude-standard
git diff --check
git diff --cached --check
git diff -- domain/
git diff --cached -- domain/
git diff ed0c772 -- domain/
git diff --stat
git diff --cached --stat
```

En Ruleta, termina una ronda y comprueba **Volver a jugar**, **Volver al mapa** y **Ver mesa**. En el caso controlado, una victoria apostando a Rojo dejó 65 fichas. El bucle de Ruleta cobró una sola vez 15 y el crupier mostró 50. En otro recorrido tres derrotas dejaron 5 fichas. El botón permaneció deshabilitado e indicó **Fichas insuficientes**. **Ver mesa** conservó el 14, la apuesta y el saldo. Al volver al mapa, posición y saldo coincidieron con la sesión.

En el menú abre Configuración, cambia el tamaño de la ventana, modifica los controles y cierra mediante Escape o **Cerrar**. Abre de nuevo para verificar los valores y reinicia la aplicación. El ensayo se hizo en Xephyr. El botón de maximización del gestor de ventanas no se ejerció de forma independiente.

## Validación

- Gradle ejecutó 91 pruebas de `domain` y 43 de `core`, con cero fallos, errores y omisiones. `RouletteReplayTest` añade la repetición tras 65 fichas, el coste del bucle, el bloqueo durante la entrega y el caso de saldo insuficiente.
- En escritorio se comprobaron ambos personajes y mascotas en las siete resoluciones solicitadas. Se redimensionó durante el giro, durante el overlay y al entrar al crupier. Los cinco giros del recorrido de prueba llegaron a cinco acciones y cinco inicios. Se probaron la admisión desde el overlay y la admisión desde la mesa. El arnés fija la semilla solamente para estas pruebas.
- Configuración se abrió a 1024×768 y permaneció abierta al pasar por 1280×720, 1366×768, 1920×1080, 1920×1200, 2560×1440 y 2560×1600. Se comprobaron el bloqueo del menú de fondo, los cuatro sliders, las seis opciones, ambos cierres y la persistencia en un segundo proceso. También se redimensionó la confirmación de abandono y se comprobó el ajuste de un aviso del mapa a dos líneas.

## Evidencias

- Configuración antes y después en [4:3](capturas/iteracion-2/config-1024x768.webp), [16:9](capturas/iteracion-2/config-1280x720.webp) y [16:10](capturas/iteracion-2/config-1920x1200.webp).
- [Ruleta antes y después con Sexpeda y Tato](capturas/iteracion-2/mesa-antes-despues.webp) y [Dr. Humo y Luke](capturas/iteracion-2/dr-humo-luke.webp).
- [Aviso de entrada en el mapa](capturas/iteracion-2/mapa-confirmacion.webp) y [regreso con saldo confirmado](capturas/iteracion-2/mapa-regreso.webp).
- [Mesa terminada](capturas/iteracion-2/mesa-terminada.webp), [victoria](capturas/iteracion-2/victoria.webp), [derrota](capturas/iteracion-2/derrota.webp) y [saldo insuficiente](capturas/iteracion-2/saldo-insuficiente.webp).
- [Recibo de repetición de 65 a 50 fichas](capturas/iteracion-2/repeticion-65-a-50.webp).
