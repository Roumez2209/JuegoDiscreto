> Auditoría histórica del PR #24 antes de la integración selectiva. Las referencias a Hold’em describen la rama auditada. Esta integración conserva PokerTable y PokerRoundRenderer.

# Auditoría de Graph Syndicate

## 1. Resumen general

La revisión partió de `b1a0635` en `refactor/final-audit`, con el árbol de trabajo y el índice limpios. El repositorio no tenía `AGENTS.md` ni fuentes LaTeX versionadas. Se conectó la implementación real de SLOT a la fábrica compartida, se añadieron verificaciones de su liquidación y se actualizaron las instrucciones de ejecución y las reglas publicadas.

## 2. Archivos revisados por módulo

El inventario de abajo registra el alcance estructural. El analizador sintáctico de Java leyó las 212 unidades al cierre, incluidas las herramientas de captura. La revisión de comportamiento se concentró en la sesión, el grafo, las mesas, la integración de SLOT y los escenarios descritos en este informe. La inspección estructural y las pruebas automatizadas tienen un alcance distinto de la revisión manual de cada método.

| Grupo | Unidades Java iniciales | Unidades Java al cierre |
| --- | ---: | ---: |
| Dominio, producción | 62 | 63 |
| Dominio, pruebas | 23 | 24 |
| Frontend, producción | 99 | 99 |
| Frontend, pruebas y auxiliares | 18 | 18 |
| Escritorio, producción | 2 | 2 |
| Escritorio, desarrollo | 3 | 2 |
| Escritorio, pruebas | 1 | 1 |
| Herramientas de captura | 3 | 3 |
| **Total** | **211** | **212** |

También se inventariaron 16 scripts, configuraciones de Gradle y workflows fuera de Java. Se excluyeron el Wrapper, las dependencias, los binarios, los recursos gráficos y sonoros y los archivos generados. El inventario reúne 228 rutas al cierre.

## 3. Archivos documentados

La fase de comentarios modificó siete unidades existentes. Se compararon los tokens de cada archivo contra su versión anterior omitiendo comentarios y espacios. Las siete comparaciones coincidieron.

- `GameSession.java`, `Graph.java`, `HoldemHand.java` y `RouletteRules.java`.
- `SlotMotion.java`, `Lwjgl3Launcher.java` y `OraclePuzzleTest.java`.

El README y cuatro guías existentes se actualizaron en español. Falta la documentación exhaustiva de los demás archivos fuente y la comprobación sistemática del idioma de sus comentarios.

## 4. Arquitectura del proyecto

`domain` contiene el grafo, la sesión, la contabilidad y las reglas de las mesas. Su configuración de Gradle declara JUnit para las pruebas. `core` depende de `domain` y de LibGDX. Las pantallas envían acciones mediante `SessionController` y reciben estados, vistas y resultados. `lwjgl3` arranca LibGDX y separa los accesos de desarrollo del ejecutable normal.

`GameApiFactories.casinoTables()` selecciona Hold’em para la aplicación. `CasinoTableFactory` conserva la creación de la variante de Póker anterior para sus consumidores actuales. Las sesiones de escritorio y desarrollo comparten la creación de la mesa real de SLOT.

## 5. Errores encontrados

| Gravedad | Archivo y punto | Descripción, causa y consecuencia | Corrección y comprobación |
| --- | --- | --- | --- |
| MEDIO | `CasinoTableFactory.create`, `DevelopmentSession.prepare` | La fábrica devolvía una mesa de demostración para SLOT. La implementación real vivía en el conjunto de fuentes de desarrollo. Una sesión creada con la fábrica y una política que autorizara SLOT recibía un resultado `DEMO`. | Se trasladó `SlotTable` al dominio y se reutiliza desde ambos lanzadores. `OracleSessionTest`, `SlotPresentationFlowTest`, `RouletteIntegrationTest` y `DevelopmentSessionTest`. |
| MEDIO | `GameSession`, política de bonus | La política predeterminada devuelve falso. Una partida normal nunca activa SLOT. Los documentos del proyecto registran que falta acordar el disparador. | Pendiente. La disponibilidad del bonus y el retorno ya se verifican con política inyectada y en el acceso de desarrollo. |
| BAJO | `README.md`, `CASINO_PRESENTATION.md`, `FRONTEND_ARCHITECTURE.md`, `SESSION_API_CONTRACT.md`, `SLOT.md` | Había afirmaciones antiguas sobre mesas provisionales, estado de integración y premios. Podían confundir al preparar la sustentación. | Se contrastaron las secciones editadas con las fábricas y las reglas ejecutadas. |
| BAJO | `tools/slot-visual-test/run.sh`, `SlotCapture.main` | Faltaba 1536 × 864. El escalado de la ventana podía entregar un framebuffer de dimensiones distintas a las solicitadas. | Se añadió esa resolución, una ventana de captura sin decoraciones y un mensaje con las dimensiones reales. La ejecución con X11 comprobó las siete resoluciones. |

## 6. Errores corregidos

Se corrigieron tres hallazgos. Quedó pendiente el disparador de SLOT en la partida normal.

| Gravedad | Registrados | Corregidos |
| --- | ---: | ---: |
| CRÍTICO | 0 | 0 |
| ALTO | 0 | 0 |
| MEDIO | 2 | 1 |
| BAJO | 2 | 2 |

## 7. Verificación matemática

- **Grafo.** La matriz contiene 6 vértices, 19 aristas y 4 lazos. `-1` marca ausencia de arista y `0` marca los seis arcos de bonus. Las consultas de peso y existencia tienen tiempo constante, y la matriz ocupa espacio cuadrático en el número de vértices. La sesión excluye el viaje voluntario a SLOT y verifica el requisito del Oráculo al evaluar sus rutas. La implementación consulta aristas directas. No hay código de Dijkstra.
- **Ruleta.** `RouletteRulesTest` verifica independientemente los conjuntos favorables y el premio bruto en las 49 apuestas y los 37 resultados. Son 1.813 pares apuesta–resultado por recorrido. El cero pertenece solo a su apuesta individual y el pago ganador es `36 × 15 / cantidad de números cubiertos`.
- **Texas Hold’em.** `HoldemHand.best` compara las 21 combinaciones de cinco cartas entre siete. Los casos existentes ejercitan categorías, desempates y manos comunitarias. El rival recibe su mano, el tablero visible, estado de apuestas e historial. Simula cartas desconocidas con otro generador, aunque su inicialización recibe la misma semilla base que la baraja.
- **Blackjack.** Una baraja de 52 cartas sin reposición. Los ases se degradan de 11 a 1 cuando hace falta. La casa se planta en 17 suave y el Blackjack natural no tiene prima. Los premios brutos publicados son 40, 20 y 0. Se conservaron esas reglas.
- **SLOT.** Los rodillos extraen con reposición de cinco símbolos. La nueva prueba recorre las 125 ternas distintas y comprueba 5 triples con 60 fichas, 60 pares exactos con 15 y 60 ternas sin premio.
- **Oráculo.** `OraclePuzzleTest` genera 1.000 acertijos dos veces por semilla, enumera todas las asignaciones y exige una solución única. Valida la conjunción de pistas en todas las filas. El análisis independiente del texto de las pistas cubre 999 semillas y la semilla 0 tiene una prueba específica. `OracleLogicTest` verifica tablas de operadores y recorre otras 1.000 semillas del generador de fórmulas.

## 8. Validación económica

La sesión normal comienza con 50 fichas. La entrada se descuenta al moverse a una mesa, el inicio consume la entrada ya pagada y la liquidación suma el premio bruto una sola vez. Se conserva `saldoFinal = saldoInicial − costoEntrada + premioBruto`. Ante un error técnico se restaura el punto anterior a la entrada. La sesión valida el rango del premio antes de sumarlo.

`GameApiContractTest`, `SessionEndgameTest`, `OracleSessionTest` y las pruebas de integración ejercitan reembolsos, estados terminales, fases activas, desbloqueo y acciones repetidas. Se comprobó que SLOT no cobra entrada ni permite un segundo pago, regresa al origen e impide que sus aristas de costo cero cuenten como salidas voluntarias.

## 9. Pruebas ejecutadas

La primera ejecución directa de ambos comandos falló al abrir el archivo de bloqueo del Wrapper porque el caché de usuario era de solo lectura en el entorno restringido. La copia de caché temporal también requirió acceso local para el daemon de Gradle. Con ese acceso y JDK 21 se ejecutó la línea base sobre una copia aislada de `b1a0635`.

| Momento | Gradle | Resultado |
| --- | --- | --- |
| Antes | `./gradlew --offline clean test` y `./gradlew --offline build` | Correcto, 212 pruebas aprobadas |
| Después | `./gradlew --offline :domain:test :core:test` | Correcto |
| Después | `./gradlew --offline clean build` | Correcto |

| Módulo | Antes ejecutadas | Después ejecutadas | Después aprobadas | Después fallidas | Después omitidas |
| --- | ---: | ---: | ---: | ---: | ---: |
| Dominio | 144 | 145 | 145 | 0 | 0 |
| Frontend | 62 | 62 | 62 | 0 | 0 |
| Escritorio | 6 | 6 | 6 | 0 | 0 |
| **Total** | **212** | **213** | **213** | **0** | **0** |

Los recuentos salen de `*/build/test-results/test/TEST-*.xml`. No se encontró JaCoCo configurado.

## 10. Validación visual

El capturador de SLOT ejecutó LWJGL3 con framebuffer de ventana a 1024 × 768, 1280 × 720, 1366 × 768, 1536 × 864, 1920 × 1080, 2048 × 1152 y 2560 × 1600. Cada resolución incluye reposo, animación, tabla de premios, pérdida, par y jackpot. Mostró ambos personajes y sus mascotas. Las capturas están en `build/slot-captures`. Para reproducirlas con una pantalla X11 del tamaño adecuado se puede ejecutar `bash tools/slot-visual-test/run.sh`.

El capturador de Hold’em renderizó de preflop a river en las siete resoluciones en un framebuffer OpenGL y verificó victoria, derrota y empate de manos, retirada, all-in y subida. También produjo capturas de Ruleta activa y su resultado. Los dos casos de Oráculo se capturaron en las siete resoluciones. Se capturaron seis escenas de la introducción en 1280 × 720, y la mesa, el resultado y la vista final de Blackjack en 1024 × 768, 1280 × 720 y 1920 × 1080. Se inspeccionaron muestras de estas pantallas y de ambos personajes. Los archivos y las hojas de contacto están en `build/audit-captures`.

Queda pendiente una matriz visual completa para cada pantalla, la verificación de audio audible, la navegación manual por toda la partida y las seis partidas de extremo a extremo solicitadas. Las manos ganadas y perdidas de Hold’em representan resultados de mesa.

## 11. Rendimiento y recursos

La inspección de las rutas de recursos de SLOT y Ruleta verificó que las texturas se reutilizan en `Skin`, que los `Pixmap` usados para construir texturas se liberan y que el renderizado de rodillos calcula la posición según el tiempo transcurrido. Se identificó el cierre centralizado de recursos en `GraphSyndicateGame` y el cierre de pantallas en `ScreenNavigator`. Quedan pendientes una medición prolongada de memoria gráfica y la revisión exhaustiva de recursos de todas las pantallas.

## 12. Problemas pendientes

- Acordar e integrar una política de producción para activar SLOT.
- Completar JavaDoc y revisión semántica archivo por archivo, incluida la documentación histórica restante.
- Completar la matriz visual, pruebas de audio y partidas de extremo a extremo desde el lanzador estándar.
- Profundizar en la separación del flujo pseudoaleatorio del rival de Hold’em y el utilizado por la baraja.

## 13. Recomendaciones futuras

Para la sustentación se pueden reproducir el cálculo del premio bruto de Ruleta, el conteo de ternas de SLOT y la asignación única del Oráculo. Una vez acordado el disparador de SLOT, conviene convertir esa regla en una prueba reproducible de partida normal y guardar evidencia visual de cada final.

## 14. Estado de preparación para la entrega

El ejecutable compila y las pruebas de la rama pasan. La corrección compartida de SLOT y la documentación actualizada permiten sustentar el cálculo del bonus y sus transiciones. La auditoría integral queda abierta por las comprobaciones y decisiones del apartado 12.

## Inventario estructural

- `.github/workflows/gradle-verification.yml`
- `build.gradle`
- `core/build.gradle`
- `core/src/main/java/com/graphsyndicate/core/GraphSyndicateGame.java`
- `core/src/main/java/com/graphsyndicate/core/audio/AudioManager.java`
- `core/src/main/java/com/graphsyndicate/core/audio/AvSettings.java`
- `core/src/main/java/com/graphsyndicate/core/character/CatInteractionController.java`
- `core/src/main/java/com/graphsyndicate/core/character/CatReaction.java`
- `core/src/main/java/com/graphsyndicate/core/character/CharacterArt.java`
- `core/src/main/java/com/graphsyndicate/core/character/CharacterCatalog.java`
- `core/src/main/java/com/graphsyndicate/core/character/CharacterDefinition.java`
- `core/src/main/java/com/graphsyndicate/core/character/CharacterEmotion.java`
- `core/src/main/java/com/graphsyndicate/core/character/CharacterSessionState.java`
- `core/src/main/java/com/graphsyndicate/core/character/CharacterTheme.java`
- `core/src/main/java/com/graphsyndicate/core/character/CompanionReaction.java`
- `core/src/main/java/com/graphsyndicate/core/character/TableMood.java`
- `core/src/main/java/com/graphsyndicate/core/character/TatoInteractionController.java`
- `core/src/main/java/com/graphsyndicate/core/character/TatoReaction.java`
- `core/src/main/java/com/graphsyndicate/core/history/RouletteHistory.java`
- `core/src/main/java/com/graphsyndicate/core/navigation/ScreenId.java`
- `core/src/main/java/com/graphsyndicate/core/navigation/ScreenNavigator.java`
- `core/src/main/java/com/graphsyndicate/core/screens/BaseScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/CasinoFinale.java`
- `core/src/main/java/com/graphsyndicate/core/screens/CharacterSelectionScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/IntroScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MainMenuScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapBoard.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapCurve.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapDestinationPanel.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapLayout.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapMedallion.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapTravel.java`
- `core/src/main/java/com/graphsyndicate/core/screens/MapViewMode.java`
- `core/src/main/java/com/graphsyndicate/core/screens/ResultScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/TicketScreen.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/BlackjackRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/GenericRoundRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/HoldemRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/OracleRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/PokerCardActor.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/PokerComparison.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/PokerControl.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/PokerDealAnimation.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/PokerHandCaption.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/PokerRoundRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteBetBoard.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteBets.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteHistoryWidget.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteReveal.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteRoundRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteWheelArt.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RouletteWheelGeometry.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RoundRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/RoundRenderers.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/SlotArtwork.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/SlotCelebration.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/SlotMotion.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/SlotPaytable.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/SlotRenderer.java`
- `core/src/main/java/com/graphsyndicate/core/screens/table/TableScreen.java`
- `core/src/main/java/com/graphsyndicate/core/session/GameApiFactories.java`
- `core/src/main/java/com/graphsyndicate/core/session/SessionController.java`
- `core/src/main/java/com/graphsyndicate/core/session/UiStep.java`
- `core/src/main/java/com/graphsyndicate/core/ui/AmbientShader.java`
- `core/src/main/java/com/graphsyndicate/core/ui/AnimatedBackground.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ArtLayout.java`
- `core/src/main/java/com/graphsyndicate/core/ui/AvDialog.java`
- `core/src/main/java/com/graphsyndicate/core/ui/CasinoButton.java`
- `core/src/main/java/com/graphsyndicate/core/ui/CatCompanionActor.java`
- `core/src/main/java/com/graphsyndicate/core/ui/CharacterEmotionWidget.java`
- `core/src/main/java/com/graphsyndicate/core/ui/CharacterPreview.java`
- `core/src/main/java/com/graphsyndicate/core/ui/CharacterSelectionCard.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ChipFlight.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ConfirmDialog.java`
- `core/src/main/java/com/graphsyndicate/core/ui/DealerPortrait.java`
- `core/src/main/java/com/graphsyndicate/core/ui/DesignStage.java`
- `core/src/main/java/com/graphsyndicate/core/ui/DisplayText.java`
- `core/src/main/java/com/graphsyndicate/core/ui/FeltPanel.java`
- `core/src/main/java/com/graphsyndicate/core/ui/Hud.java`
- `core/src/main/java/com/graphsyndicate/core/ui/MessageBanner.java`
- `core/src/main/java/com/graphsyndicate/core/ui/NavigationBar.java`
- `core/src/main/java/com/graphsyndicate/core/ui/Panel.java`
- `core/src/main/java/com/graphsyndicate/core/ui/PokerSummaryDialog.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ReplayControl.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ResultBanner.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ResultReactionOverlay.java`
- `core/src/main/java/com/graphsyndicate/core/ui/RouteLine.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ScreenTransition.java`
- `core/src/main/java/com/graphsyndicate/core/ui/StreakIndicator.java`
- `core/src/main/java/com/graphsyndicate/core/ui/TableCharacterPose.java`
- `core/src/main/java/com/graphsyndicate/core/ui/TableDialogue.java`
- `core/src/main/java/com/graphsyndicate/core/ui/TableIcon.java`
- `core/src/main/java/com/graphsyndicate/core/ui/TatoCompanionActor.java`
- `core/src/main/java/com/graphsyndicate/core/ui/TokenIndicator.java`
- `core/src/main/java/com/graphsyndicate/core/ui/UiText.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ViewItemWidget.java`
- `core/src/main/java/com/graphsyndicate/core/ui/ViewportDialog.java`
- `core/src/main/java/com/graphsyndicate/core/ui/theme/FontConfig.java`
- `core/src/main/java/com/graphsyndicate/core/ui/theme/SkinFactory.java`
- `core/src/main/java/com/graphsyndicate/core/ui/theme/Styles.java`
- `core/src/main/java/com/graphsyndicate/core/ui/theme/Theme.java`
- `core/src/test/java/com/graphsyndicate/core/character/CharacterPresentationTest.java`
- `core/src/test/java/com/graphsyndicate/core/character/CharacterThemeTest.java`
- `core/src/test/java/com/graphsyndicate/core/character/TatoPresentationTest.java`
- `core/src/test/java/com/graphsyndicate/core/history/RouletteHistoryTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/MapIntegrationTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/RouletteReplayTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/PokerRoundRendererTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/PokerSceneChecks.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/RouletteIntegrationTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/RouletteRevealTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/RoundRenderersTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/SlotRendererTest.java`
- `core/src/test/java/com/graphsyndicate/core/screens/table/TableMoodTest.java`
- `core/src/test/java/com/graphsyndicate/core/session/DemoSessionFlowTest.java`
- `core/src/test/java/com/graphsyndicate/core/session/FakeGameApi.java`
- `core/src/test/java/com/graphsyndicate/core/session/SessionControllerTest.java`
- `core/src/test/java/com/graphsyndicate/domain/FinaleFlowTest.java`
- `core/src/test/java/com/graphsyndicate/domain/SlotPresentationFlowTest.java`
- `domain/build.gradle`
- `domain/src/main/java/com/graphsyndicate/domain/ActionResult.java`
- `domain/src/main/java/com/graphsyndicate/domain/ActionStatus.java`
- `domain/src/main/java/com/graphsyndicate/domain/GameApi.java`
- `domain/src/main/java/com/graphsyndicate/domain/GameSession.java`
- `domain/src/main/java/com/graphsyndicate/domain/GameState.java`
- `domain/src/main/java/com/graphsyndicate/domain/GameStatus.java`
- `domain/src/main/java/com/graphsyndicate/domain/MoveOption.java`
- `domain/src/main/java/com/graphsyndicate/domain/MoveResult.java`
- `domain/src/main/java/com/graphsyndicate/domain/MoveStatus.java`
- `domain/src/main/java/com/graphsyndicate/domain/Player.java`
- `domain/src/main/java/com/graphsyndicate/domain/RoundPhase.java`
- `domain/src/main/java/com/graphsyndicate/domain/StartResult.java`
- `domain/src/main/java/com/graphsyndicate/domain/StartStatus.java`
- `domain/src/main/java/com/graphsyndicate/domain/demo/DemoAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/demo/DemoTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/demo/DemoTableFactory.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/blackjack/BlackjackAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/blackjack/BlackjackRules.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/blackjack/BlackjackTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/BooleanExpression.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/LogicalOperator.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/OracleAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/OracleChallenge.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/OracleChallengeGenerator.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/OraclePuzzle.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/OracleStory.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/oracle/OracleTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/HoldemAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/HoldemHand.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/HoldemOpponent.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/HoldemTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerBestHand.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerCard.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerDeck.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerHandCategory.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerHandEvaluator.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerHandValue.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerShowdown.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/PokerTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/Rank.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/poker/Suit.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/roulette/RouletteAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/roulette/RouletteBet.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/roulette/RouletteBetType.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/roulette/RouletteRules.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/roulette/RouletteTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/slot/SlotRules.java`
- `domain/src/main/java/com/graphsyndicate/domain/games/slot/SlotTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/map/Graph.java`
- `domain/src/main/java/com/graphsyndicate/domain/map/Vertex.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/ActionOption.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/CasinoTableFactory.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/InspectableTable.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/PlayerAction.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/RoundOutcome.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/RoundView.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/Table.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/TableFactory.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/TableType.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/TurnResult.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/ViewItem.java`
- `domain/src/main/java/com/graphsyndicate/domain/table/ViewKind.java`
- `domain/src/test/java/com/graphsyndicate/domain/BlackjackTableTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/DomainSmokeTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/GameApiContractTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/GameSessionTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/GraphTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/HoldemSessionTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/OracleSessionTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/OracleUnlockTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/PlayerTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/PokerDeckTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/PokerHandEvaluatorTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/PokerTableTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/RouletteRulesTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/RouletteTableTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/ScriptedTable.java`
- `domain/src/test/java/com/graphsyndicate/domain/SessionEndgameTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/TableTypeTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/oracle/OracleLogicTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/oracle/OraclePuzzleTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/oracle/OracleStoryTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/poker/HoldemHandTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/poker/HoldemTableTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/poker/PokerShowdownTest.java`
- `domain/src/test/java/com/graphsyndicate/domain/games/slot/SlotTableTest.java`
- `gradle.properties`
- `gradle/gradle-daemon-jvm.properties`
- `lwjgl3/build.gradle`
- `lwjgl3/src/development/java/com/graphsyndicate/core/lwjgl3/DevelopmentLauncher.java`
- `lwjgl3/src/development/java/com/graphsyndicate/domain/DevelopmentSession.java`
- `lwjgl3/src/main/java/com/graphsyndicate/core/lwjgl3/Lwjgl3Launcher.java`
- `lwjgl3/src/main/java/com/graphsyndicate/core/lwjgl3/StartupHelper.java`
- `lwjgl3/src/test/java/com/graphsyndicate/domain/DevelopmentSessionTest.java`
- `settings.gradle`
- `tools/blackjack-visual-test/BlackjackCapture.java`
- `tools/blackjack-visual-test/run.ps1`
- `tools/generate_casino_audio.py`
- `tools/generate_character_audio.py`
- `tools/poker-visual-test/PokerCapture.java`
- `tools/poker-visual-test/run.ps1`
- `tools/poker-visual-test/run.sh`
- `tools/prepare_character_art.py`
- `tools/prepare_native_atlas.py`
- `tools/slot-visual-test/SlotCapture.java`
- `tools/slot-visual-test/run.sh`
