# El Oráculo — La última mentira

El Oráculo se abre tras completar Ruleta, Póker y Blackjack. Entrar cuesta 40 fichas y da tres oportunidades dentro de la misma ronda. Resolver el caso activa la victoria global con premio bruto de cero fichas. Las teorías incompletas o inválidas conservan las oportunidades.

## La cámara del Oráculo

Las cartas ilustradas del archivo muestran la pista y sus letras asociadas. **Abrir evidencia** amplía la ilustración y la fórmula. Al volver al tablero, los hechos relacionados conservan el realce. **Pistas** permite hacer el recorrido inverso desde cada hecho.

Cada tarjeta ofrece **Verdadero**, **Falso** y **Desconocido**. Puedes cambiar de estado directamente. El encabezado y el pie indican el progreso. **Presentar teoría** se habilita cuando todos los hechos quedan determinados. **Borrar teoría** restablece las asignaciones.

La guía aparece la primera vez que abres el Oráculo en la aplicación. Puedes cerrarla o abrirla otra vez desde **Guía**. Su ejercicio de dos luces evalúa XOR con el mismo operador del dominio y es independiente del caso de la ronda.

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

## Arte y comprobación de escritorio

Los recursos del Oráculo están en `assets/casino/oracle`. La cámara y la hoja de ocho ilustraciones se generaron como arte original, se recortaron y se adaptaron al tamaño de juego. Los tres sellos de estado se dibujaron sobre una cuadrícula de píxeles. La interfaz reutiliza el retrato de la mesa y carga las texturas en el `Skin` compartido, que las libera al cerrar el juego.

Con Java 21 y una sesión gráfica, ejecuta `bash tools/oracle-visual-test/run.sh`. Guarda las capturas en `build/oracle-redesign/despues`. La herramienta dispara las acciones de Scene2D y verifica el acceso a los controles en 1024 × 768, 1280 × 720, 1366 × 768 y 1920 × 1080. Usa una sesión de desarrollo y el caso de la caja fuerte para reproducir los mismos estados.

La verificación con Java 21 ejecutó `:domain:test`, `:core:test` y `build`. Los informes registraron 209 pruebas aprobadas. La prueba gráfica verificó cómo abrir y volver a consultar la guía, examinar evidencias, resaltar los hechos vinculados, cambiar los tres estados, y conservar las fichas en el mismo expediente. Las dos resoluciones menores usan animaciones y recorren el regreso al mapa tras la derrota. Las dos mayores usan movimiento reducido y llegan al desenlace de victoria.

Las capturas del tablero previo están en `build/oracle-redesign/antes` a 1280 × 720 y 1920 × 1080. Durante la captura se ejecutó la selección de la pista musical del Oráculo con salida de audio desactivada. Queda pendiente comprobarla de oído.
