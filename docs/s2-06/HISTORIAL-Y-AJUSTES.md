# Historial de Ruleta y ajustes de interfaz

La intervención comenzó en `2abc1fd`, en la rama `feature/front-roulette`, con el árbol de trabajo y el índice limpios. Codex implementó los cambios bajo la supervisión de Ricardo Cepeda.

| Tarea | Causa | Cambio y archivos |
| --- | --- | --- |
| BUG-01 | Repetir sustituía el esmalte original por un estilo verde propio. Las filas usaban alturas y separaciones distintas. | `ReplayControl`, `RouletteRoundRenderer` y `ResultReactionOverlay` comparten el botón rojo, la altura y el espaciado. El coste y el bloqueo siguen consultándose en la sesión. |
| BUG-02 | La placa de cuenta reservaba menos espacio vertical para sus indicadores que para la sombra y el marco. Los indicadores usaban alineaciones distintas. | `Hud`, `TokenIndicator` y `StreakIndicator` reservan espacio interior y centran iconos y textos. El saldo agrupa los miles y la información secundaria libera ancho para saldos grandes. |
| BUG-03 | El pie de los nombres tenía una altura fija que no contemplaba las métricas de la fuente. | `CharacterEmotionWidget` mide su pie y separa el divisor, los nombres y el margen inferior. Conserva los atlas, las proporciones y las zonas interactivas. |
| BUG-04 | El contador ampliado de la taquilla podía superar su placa con un saldo largo. | `TicketScreen` ajusta el tamaño preferido al ancho y la altura disponibles y limita el pulso dentro de ese espacio. |
| FEATURE-01 | El resultado solo vivía en la ronda y su pantalla. | `GraphSyndicateGame`, `TableScreen`, `RouletteRoundRenderer` y `ResultReactionOverlay` integran el nuevo `RouletteHistory` y el nuevo `RouletteHistoryWidget`. `RouletteHistoryTest` cubre persistencia y elegibilidad. |

## Registro y revelación

`TableScreen` registra la resolución al recibir el resultado oficial de la acción. El almacén acepta una ronda terminada de Ruleta con resultado de victoria o derrota y un número válido. Cada resolución aceptada recibe un identificador propio. Dos giros con el mismo número se guardan por separado. Volver a mostrar el resultado se limita a leer una copia del historial.

`RouletteHistory` pertenece a la aplicación y guarda hasta 100 resultados en un espacio de preferencias separado de la configuración audiovisual. El lector conserva las filas válidas si encuentra datos dañados. Los fallos de almacenamiento generan un diagnóstico y dejan disponible el historial en memoria mientras la aplicación sigue abierta. Se muestran hasta 12 resultados, del más reciente al más antiguo. La rueda y el historial comparten los colores derivados de las reglas. El panel difiere la incorporación visual hasta que termina la revelación. Saldo, premios y probabilidades siguen a cargo del dominio.

## Validación

```bash
./gradlew :domain:test :core:test --console=plain
./gradlew clean :domain:test :core:test :lwjgl3:build --console=plain
./gradlew :lwjgl3:run
```

La suite contiene 91 pruebas de `domain` y 48 de `core`, incluidas cinco nuevas de historial. En escritorio se comprobó una repetición de 65 a 50 fichas, tres derrotas hasta 5 fichas con repetición deshabilitada, la consulta de rondas terminadas, la navegación de vuelta al mapa y cinco rondas con el mismo número registradas por separado. Un segundo arranque leyó las cinco entradas. Una ejecución independiente cerrada durante el giro conservó la entrada al reiniciar y mantuvo oculto el número antes del cierre.

Se ejecutaron 1024 × 768, 1280 × 720, 1366 × 768, 1920 × 1080, 1920 × 1200, 2560 × 1440 y 2560 × 1600 con la mesa y los resultados abiertos. La auditoría de escritorio cubrió menú, selector, taquilla, configuración, mapa, crupier, Póker y Ruleta. Se verificaron el HUD con saldos desde cero hasta 2.147.483.647 y los dos perfiles. Quedan pendientes el gesto de maximizar y restaurar mediante el administrador de ventanas y la inspección visual de SLOT mediante su acceso de bonus.

Para reproducir el flujo en escritorio, entrar a Ruleta, completar una apuesta, observar la ficha al terminar el giro y elegir **Ver mesa**. Volver al mapa, crear otra partida con el otro perfil y entrar a Ruleta de nuevo. Cerrar y abrir el juego para comprobar el mismo orden. Intentar repetir con saldo suficiente y comprobar el coste que ofrece la sesión. Repetir cuando el coste exceda el saldo para comprobar el motivo y el estado deshabilitado.

## Capturas del juego

- [Victoria antes y después](capturas/historial/victoria-antes-despues.webp), [interacción del botón](capturas/historial/boton-interaccion.webp), [derrota con repetición deshabilitada](capturas/historial/derrota.webp) y [mesa terminada](capturas/historial/mesa-terminada.webp).
- [Sexpeda y Tato](capturas/historial/mapa-sexpeda.webp), [Dr. Humo y Luke](capturas/historial/mapa-humo.webp), [saldo de 2.147.483.647](capturas/historial/saldo-maximo.webp) y [configuración](capturas/historial/configuracion.webp).
- [Historial vacío](capturas/historial/historial-vacio.webp), [otra partida](capturas/historial/otra-partida.webp), [reinicio](capturas/historial/reinicio.webp), [reinicio tras cerrar durante el giro](capturas/historial/reinicio-durante-giro.webp) y [escalado en 4:3, 16:9 y 16:10](capturas/historial/escalado.webp).

Las imágenes son capturas de escritorio. Las comparaciones y series de resoluciones agrupan capturas tomadas en ejecuciones reales. El historial reutiliza la geometría y los colores de Ruleta y no añade recursos gráficos de ejecución.
