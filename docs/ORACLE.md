# El Oráculo y la satisfacibilidad proposicional

El objetivo es proponer valores booleanos que hagan verdadera una fórmula. El Oráculo se abre tras completar una ronda en Ruleta, Póker y Blackjack. Una derrota en cualquiera de esas mesas cuenta como ronda completada. SLOT queda fuera del requisito. La arista al Oráculo cuesta 40 fichas, que cobra `GameSession` al aceptar el movimiento.

## Operadores

| A | ¬A |
| --- | --- |
| F | V |
| V | F |

| A | B | AND ∧ | OR ∨ | XOR ⊕ | IMPLIES → | IFF ↔ |
| --- | --- | --- | --- | --- | --- | --- |
| F | F | F | F | F | V | V |
| F | V | F | V | V | V | F |
| V | F | F | V | V | F | F |
| V | V | V | V | F | V | V |

La negación invierte el valor. AND requiere dos valores verdaderos. OR requiere al menos uno. XOR requiere valores distintos. La implicación equivale a `¬A ∨ B`. El bicondicional exige valores iguales.

## Fórmulas y asignaciones

`BooleanExpression` representa un árbol inmutable. Las hojas son variables, `Not` tiene un hijo y `Binary` tiene dos. Se obtiene la representación textual al recorrer el árbol. La evaluación aplica `LogicalOperator` a los resultados de los hijos.

Una fórmula es satisfacible si alguna asignación produce verdadero. Una tautología siempre es verdadera y una contradicción siempre es falsa. Una contingencia tiene ambos resultados posibles. En el Oráculo cada variable además debe ser influyente. Para cada variable existe un par de asignaciones que solo difieren en ella y cambian el resultado.

Ejemplo con `((A ∧ B) ∨ ¬C)` y la asignación `A=V, B=F, C=V`. Primero `V ∧ F = F` y `¬V = F`. Por tanto, `F ∨ F = F`. Cambiar solo `B` a verdadero da `V ∨ F = V`, y cambiar solo `C` a falso desde la asignación original da `F ∨ V = V`. Para comprobar la influencia de `A`, se fijan `B=V, C=V` y se compara `A=F` con `A=V`.

| A | B | C | A ∧ B | ¬C | (A ∧ B) ∨ ¬C |
| --- | --- | --- | --- | --- | --- |
| F | F | F | F | V | V |
| F | F | V | F | F | F |
| F | V | F | F | V | V |
| F | V | V | F | F | F |
| V | F | F | F | V | V |
| V | F | V | F | F | F |
| V | V | F | V | V | V |
| V | V | V | V | F | V |

La fórmula tiene cinco soluciones. La verificación acepta cualquiera de ellas.

## Generación y complejidad

Un `Random` con la semilla de la ronda elige entre 3 y 5 variables. En cada intento se barajan y la recursión las reparte en dos subárboles o introduce una negación si el subárbol cabe en la profundidad restante. Cada hoja usa una variable del reparto. El límite de profundidad es 4 operadores por camino. Con aridad máxima 2, los cuatro niveles contienen como máximo 1 + 2 + 4 + 8 = 15 operadores.

`OracleChallenge` enumera hasta 32 asignaciones. El generador compara filas que difieren en un solo bit para verificar la influencia de cada variable. Un par con resultados distintos demuestra a la vez satisfacibilidad y contingencia. Tras 100 intentos, el respaldo determinista conjuga todas las variables. Se satisfacen las variables positivas con verdadero y la negada con falso. Invertir cualquiera de esos valores altera el resultado. Una conjunción de cinco variables requiere cuatro operadores.

Con `m` nodos y profundidad `h`, evaluar una asignación recorre cada nodo una vez, en `O(m)` tiempo y `O(h)` pila, suponiendo accesos constantes al mapa. Construir y conservar la tabla cuesta `O(2ⁿ(m+n))` tiempo y `O(n·2ⁿ+h)` espacio, pues cada fila guarda `n` valores. El descubrimiento de variables mediante uniones ordenadas cuesta a lo sumo `O(m n log(n+1))` por recorrido del árbol y se hace fuera del bucle de filas. Comprobar adicionalmente la influencia de las variables cuesta `O(n·2ⁿ)` tiempo y espacio auxiliar constante sobre la tabla. Se procesa un candidato a la vez y el coste por candidato se multiplica como máximo por 100.

## Casos narrativos

Cada semilla elige un expediente del casino, como «La caja fuerte» o «Una mano marcada». Las variables corresponden a frases del mismo expediente. La versión en español se genera al recorrer los nodos del árbol, conserva los paréntesis en las cláusulas anidadas y se puede alternar con la fórmula simbólica. Por ejemplo, una implicación puede mostrarse como «si la caja fuerte está abierta, entonces (no ocurre que la alarma está encendida)».

Solo se acepta un candidato si las asignaciones uniformes fallan, como máximo la mitad de las filas son verdaderas y cada variable influye. El respaldo usa una conjunción con una variable negada, de modo que también falla tanto con todas falsas como con todas verdaderas. Tras la respuesta, el dominio publica una explicación del resultado del operador principal. Durante la ronda publica las claves `story`, `narrative` y `proposition-<nombre>`, además de la fórmula y los nombres ya existentes.

## Sesión y contrato de presentación

`CasinoTableFactory` registra `OracleTable` junto a las mesas reales. `DemoTableFactory` conserva los demos para los consumidores que los piden. El consumidor que quiera el backend real crea `new GameSession(graph, new CasinoTableFactory())`. La aplicación de escritorio conecta el Oráculo real y usa el tablero narrativo.

1. Obtener la ruta a `Vertex.ORACLE` con `getAvailableMoves()` y entrar con `moveTo(Vertex.ORACLE)`.
2. Llamar a `startRound()`. Leer `formula` y los elementos `variable-<nombre>` desde `RoundView.items()`.
3. Enviar `playAction(new OracleAction(Map.of("A", true, "B", true, "C", true)))` para el ejemplo anterior. El mapa debe incluir exactamente las variables publicadas. Los controles se construyen a partir de esos elementos porque la asignación completa es una acción compuesta.
4. Leer `ActionResult`, la vista final y `getGameStatus()`. Una entrada inválida se rechaza y conserva la ronda. Una asignación completa falsa termina la ronda con `RoundOutcome.LOST` y la partida continúa. Aplica el lazo de repetición ya existente. Una asignación verdadera termina con `RoundOutcome.WON` y `GameStatus.WON`. Las acciones posteriores quedan bloqueadas por el estado final.

### Uso con `SessionController`

La interfaz lee el texto de la expresión en el valor del elemento `formula`. Los elementos `variable-<nombre>` contienen el nombre de cada variable en su valor. La lista `RoundView.actions()` está vacía incluso durante una ronda activa porque las elecciones individuales se reúnen en una única acción compuesta al enviar el formulario.

```java
var assignment = Map.of("A", true, "B", true, "C", true);
var option = new ActionOption(new OracleAction(assignment), "Enviar asignación");
var step = controller.act(option);
```

En este ejemplo, `controller` es el `SessionController` de la pantalla y la fórmula publica exactamente las variables A, B y C. El controlador pasa `option.action()` a `GameApi.playAction`. Una asignación inválida devuelve un paso que conserva la vista de la ronda. Una asignación completa devuelve un paso de ronda terminada. La victoria global se consulta con `GameApi.getGameStatus()`.

El resultado de la ronda es explícito y su premio bruto es cero. Se reutiliza el cobro original. La vista pública expone fórmula y variables. La tabla de verdad permanece como herramienta del dominio.

## Pruebas

`OracleLogicTest` verifica las tablas de los seis conectivos, una fórmula anidada, asignaciones inválidas, soluciones múltiples, inmutabilidad, contingencia e influencia con 1000 semillas, reproducibilidad, diversidad, límites y respaldo. `OracleSessionTest` usa la sesión real con resultados controlados en las mesas previas. Comprueba el desbloqueo, el cobro, el saldo insuficiente, la conservación del desafío, la victoria global y el bloqueo de resoluciones posteriores. Las suites existentes cubren las demás mesas y el contrato de demostración.

```bash
./gradlew :domain:test
./gradlew build
```
