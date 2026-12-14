# El Oráculo — La última mentira

El Oráculo se abre tras completar Ruleta, Póker y Blackjack. Entrar cuesta 40 fichas y da tres oportunidades dentro de la misma ronda. Resolver el caso activa la victoria global con premio bruto de cero fichas. Las teorías incompletas o inválidas conservan las oportunidades.

## La cámara del Oráculo

Examina las evidencias del archivo para ver su fórmula y resaltar los hechos relacionados. En el tablero, pulsa una tarjeta para pasar de **Sin determinar** a **Confirmado**, luego a **Descartado** y de vuelta a **Sin determinar**. **Presentar teoría** se habilita cuando todos los hechos tienen una marca.

La primera teoría incorrecta recibe un aviso general. La segunda señala una evidencia que la teoría contradice y explica su operador. La tercera cierra la ronda con derrota. Puedes editar la teoría entre intentos. El tablero conserva tus marcas y el dominio usa la misma entrada pagada. Cuando desactivas el movimiento, el tablero muestra el resultado sin esperar la animación.

## Cómo se construyen los casos

Cada `OraclePuzzle` tiene semilla, identificador, escenario, introducción, dificultad, preguntas y pistas. Una pista contiene una frase y su propio árbol `BooleanExpression`. La asignación debe satisfacer simultáneamente todas las pistas, es decir, P1 ∧ P2 ∧ … ∧ Pn.

El generador selecciona uno de diez escenarios y ordena de tres a cinco hechos relacionados. Publica un hecho inicial y conecta cada hecho con el siguiente mediante una implicación o una disyunción exclusiva. Las polaridades están fijadas por la semilla. En la construcción, el hecho inicial determina el siguiente y el proceso continúa hasta fijar todos los valores. Cada paso admite un valor compatible, por lo que hay exactamente una solución y la generación termina sin reintentos. La semilla cero sirve como caso introductorio fijo. `OracleChallenge.truthTable()` permite comprobar todas las asignaciones, con un máximo de 32.

## Ejemplos reproducibles

[Cinco desafíos completos con preguntas, pistas, expresiones y soluciones](ORACLE_EJEMPLOS.md).

En «La caja fuerte», las cinco restricciones son A → B, B → C, C, A ⊕ D y ¬D. Con la alarma apagada, la cuarta pista obliga a que el guardia estuviera distraído. Las dos implicaciones fijan B y C.

## Contrato de presentación

`RoundView.items()` publica el caso, las variables, las pistas, los enlaces entre evidencias y hechos, y las oportunidades restantes. Tras el segundo error, incluye el índice de una pista falsa para la teoría presentada y la explicación de la relación. La vista no publica la asignación ganadora. La sesión recibe una `OracleAction` por teoría.

`OraclePuzzleTest` recorre 1.000 semillas y enumera sus asignaciones. `OracleSessionTest` cubre los tres intentos, la victoria en cualquier oportunidad, las acciones inválidas, la liquidación y el desbloqueo.

Para probar el caso fijo en Windows:

```powershell
.\gradlew.bat :lwjgl3:run -PdebugTable=ORACLE -Pseed=0
```

En Linux o macOS usa `./gradlew` con los mismos argumentos.
