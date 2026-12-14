# Deducción en el Oráculo

El Oráculo se abre tras completar Ruleta, Póker y Blackjack. Entrar cuesta 40 fichas. Cada entrada permite una confirmación completa. Resolver el caso da la victoria global, con premio bruto de cero fichas. Una respuesta incompleta conserva la ronda.

## Cómo se construyen los casos

Cada `OraclePuzzle` tiene semilla, identificador, escenario, introducción, dificultad, preguntas y pistas. Una pista contiene una frase y su propio árbol `BooleanExpression`. La asignación debe satisfacer simultáneamente todas las pistas, es decir, P1 ∧ P2 ∧ … ∧ Pn.

El generador selecciona uno de diez escenarios y ordena de tres a cinco hechos relacionados. Publica un hecho inicial y conecta cada hecho con el siguiente mediante una implicación o una disyunción exclusiva. Las polaridades están fijadas por la semilla. En la construcción, el hecho inicial determina el siguiente y el proceso continúa hasta fijar todos los valores. Cada paso admite un valor compatible, por lo que hay exactamente una solución y la generación termina sin reintentos. La semilla cero sirve como caso introductorio fijo. `OracleChallenge.truthTable()` permite comprobar todas las asignaciones, con un máximo de 32.

El jugador lee las pistas y responde **Sí** o **No**. **Ver lógica** alterna entre el texto y la expresión de cada pista. **Limpiar respuestas** restablece todas las elecciones. Al confirmar, el dominio evalúa la asignación y publica el veredicto por pista y el razonamiento. La vista previa expone las preguntas y las restricciones, sin una tabla de verdad, una asignación de solución ni indicadores de acierto.

## Ejemplos reproducibles

| Semilla | Escenario | Pista literal | Solución en orden A–E |
| --- | --- | --- | --- |
| 0 | La caja fuerte | Si el guardia estaba distraído, el crupier tomó la llave. | Sí, Sí, Sí, No |
| 1 | El secreto del casino | La gerente no abrió el cajón o el plano estaba en el archivo, pero no ambas cosas. | No, No, No |
| 42 | La carta desaparecida | Si la cámara no registró el reparto, el rival vio la carta. | No, Sí, Sí, No |
| 73 | El guardia sospechoso | Si la puerta lateral no quedó abierta, el relevo anotó la hora. | Sí, No, Sí, No, Sí |
| 120 | La última apuesta | Si el jugador entregó las fichas, la cajera archivó el recibo. | No, No, No, Sí, Sí |

En «La caja fuerte», las cinco restricciones son A → B, B → C, C, A ⊕ D y ¬D. Con la alarma apagada, la cuarta pista obliga a que el guardia estuviera distraído. Las dos implicaciones fijan B y C.

## Contrato de presentación

`RoundView.items()` publica `story`, `narrative`, `difficulty`, `variable-<letra>`, `proposition-<letra>` y `clue-<índice>`. Cada pista lleva el texto en la etiqueta y la expresión en el valor. Tras confirmar se añaden `verdict-<índice>` y `reasoning`. La ronda recibe una única `OracleAction` con un mapa completo de booleanos. La lógica del dominio funciona sin LibGDX.

`OraclePuzzleTest` recorre 1000 semillas y enumera todas las asignaciones de cada caso. `OracleSessionTest` cubre el desbloqueo, cobro, rechazo de acciones inválidas, saldo insuficiente, intento único y victoria global.
