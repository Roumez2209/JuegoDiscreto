# Validación audiovisual de la taquilla

[Grabación con audio del juego](capturas/audiovisual/flujo.mp4)

Las imágenes proceden del framebuffer de LWJGL3 a 1280×720. La grabación contiene audio real de OpenAL capturado en un dispositivo temporal dedicado al juego. Incluye la bienvenida, el depósito y viaje de fichas, la apertura de puertas, el mapa, cobros, demostraciones y las preferencias audiovisuales. Las capturas fijas incorporan el ajuste final del espaciado del icono junto al saldo.

| Escena | Capturas y observaciones |
|---|---|
| Bienvenida | [Saludo](capturas/audiovisual/saludo.png) · [Dueño colocando las fichas](capturas/audiovisual/mostrador.png) |
| Movimiento de fichas | [Fichas hacia el HUD](capturas/audiovisual/fichas-al-hud.png) · [Recibo y puertas abiertas](capturas/audiovisual/puertas-abiertas.png) |
| Mesas disponibles | [Ruleta](capturas/audiovisual/crupier-ruleta.png) · [Póker](capturas/audiovisual/crupier-poker.png) · [Blackjack](capturas/audiovisual/crupier-blackjack.png) · [Oráculo](capturas/audiovisual/crupier-oraculo.png) |
| Pago de entrada | [Cobro de Ruleta](capturas/audiovisual/cobro-ruleta.png) · [Cobro del Oráculo](capturas/audiovisual/cobro-oraculo.png) |
| Resultados | [Devolución DEMO](capturas/audiovisual/demostracion.png) · [Victoria con mesa de prueba](capturas/audiovisual/victoria-fixture.png) · [Derrota con mesa de prueba](capturas/audiovisual/derrota-fixture.png) |
| Configuración | [Volúmenes, partículas y opciones con CRT activado](capturas/audiovisual/configuracion.png) |
| SLOT | [Escena del crupier con datos de prueba](capturas/audiovisual/slot-fixture.png). S1-06 reserva el acceso jugable para el futuro evento de bonus |

## Verificaciones ejecutadas

- Gradle ejecutó `:domain:test` (83 pruebas), `:core:test` (16 pruebas), `:core:build`, `:lwjgl3:build`, `build` y `:lwjgl3:run`. El lanzador abrió y cerró la ventana normalmente.
- El recorrido con sesiones de demostración contrastó el saldo inicial de 50 con el saldo al final de la taquilla. Verificó los cargos de Ruleta (15), Póker (25), Blackjack (20) y Oráculo (40), y el bloqueo del Oráculo antes de completar las otras tres mesas.
- Se activaron las opciones de omitir introducciones, movimiento reducido y CRT. Cambiar los niveles actualizó la configuración. Reentrar en la mesa sin terminar la ronda conservó el saldo posterior al cargo. La devolución de demostración lo restauró una sola vez.
- La prueba de victoria y derrota inyectó dos mesas de prueba a través del `GameSession` de producción. La primera publicó `WON` y acreditó 32 fichas desde 35. La segunda publicó `LOST` con premio cero y mantuvo 52 después de pagar su entrada. La demostración normal conserva `DEMO`.
- El recorrido terminó con **Salir**. Una consulta OpenGL confirmó la liberación del atlas de la taquilla. `git diff --check` pasó.

Para revisar manualmente, ejecuta `./gradlew :lwjgl3:run` y elige **Nueva partida**. Deja terminar la entrega y pulsa una puerta o **Entrar al casino**. Desde el mapa abre una mesa, deja que el crupier reciba las fichas y elige **Jugar**. Luego comprueba la devolución de demostración. En **Configuración**, habilita **Omitir introducciones**, repite una entrada y comprueba que el saldo corresponde a un solo cargo.

[Arquitectura audiovisual](FRONTEND_ARCHITECTURE.md) · [Recursos y procedencia](ASSET_MANIFEST.md)
