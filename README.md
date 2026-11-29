# Graph Syndicate

Juego 2D de estrategia en un casino clandestino. Proyecto final de **Matemáticas Discretas I** (Universidad Nacional de Colombia, 2026-II). Ejes: **grafos y conteo**.

El jugador empieza en `START` con **50 fichas**, recorre un grafo dirigido ponderado de 7 lugares, juega mesas y trata de vencer al **Oráculo**, el Jefe final. Todas las mesas son juegos naturales: el jugador juega y decide, no responde preguntas tipo examen.

> **Regla central del profesor:** la matemática es el motor del juego. Si se quita el modelo matemático, el juego no debe poder funcionar.

*Reglas vigentes: documento "Reglas del juego v0.2" (26 nov 2026), que reemplaza a la v0.1.*

## Cómo se gana y se pierde

- **Victoria:** vencer al Oráculo, habiendo jugado antes Ruleta, Bóveda y Póker al menos una vez. Perder contra el Oráculo no termina la partida: se puede reintentar si alcanzan las fichas o volver a otra mesa.
- **Derrota:** ruina (no se puede pagar ninguna entrada voluntaria, hoy `C < 10`) sin que Redención salve al jugador. Después hay reinicio total: 50 fichas, `M` vacío y racha 0.

## Modelo matemático

El casino es un grafo dirigido ponderado `G = (V, E, w)`:

- `V = {START, ROULETTE, VAULT, POKER, BOSS, BONUS, REDEMPTION}`.
- `E` tiene **30 aristas**: 16 voluntarias (12 entre vértices distintos y 4 lazos) y 14 de desvío.
- `w(u, v)`: en las aristas voluntarias es la **entrada del destino** (10, 20, 25 o 40); en los desvíos es 0.

El **estado** es `S = (u, C, M, o, r)`: mesa actual, fichas, mesas jugadas (`M ⊆ {ROULETTE, VAULT, POKER}`), origen del desvío y racha de victorias.

```
Valida(S, v)  ⇔  (u, v) ∈ E_vol  ∧  C ≥ w(u, v)  ∧  ( v = BOSS ⇒ M = {ROULETTE, VAULT, POKER} )

δ(S, v, x) = ( v,  C − w(u, v) + payout(v, x),  M ∪ ({v} ∩ T),  ∅,  r' )
r' = r + 1  si payout(v, x) > w(u, v)  (ganancia neta);   r' = 0  en otro caso
```

**Invariante:** `C ≥ 0` en toda la partida (por inducción sobre el número de movimientos).

**Costos mínimos de `START` al Jefe:** 70 por aristas voluntarias (10 + 20 + 40) y 95 pasando por las tres mesas (10 + 20 + 25 + 40). Con 50 fichas hay que ganar al menos 45 por el camino.

Las matrices de adyacencia `A` y de pesos `W` y los diagramas de flujo están en el documento "02 Modelo, grafo y diagramas de flujo".

## Mesas

| Mesa | Entrada | Qué hace el jugador | Matemática |
|---|---|---|---|
| Ruleta | 10 | Ruleta europea de 37 casillas (0 a 36). Apuesta a un número, color, par/impar, mitad, docena o columna | `P(F) = \|F\|/37`; pago `m = (36 − f)/f` |
| Bóveda | 20 | Adivina un código de `k` diales con `n` símbolos sin repetir, con `T` intentos | `P(n, k)` y descarte de candidatos |
| Póker | 25 | 2 cartas, decide continuar o retirarse, recibe 1 más (3 en total) contra una casa-bot | `C(52, 3) = 22100` manos por categoría |
| Oráculo (propuesta) | 40 | Adivina un camino secreto de largo `k` desde el Jefe | `(A^k)[i][j]` |
| Bonus | 0 | Tragaperras de 3 rodillos: solo gira | `n^k` y conteo por categoría |
| Redención | 0 | Blackjack con la baraja del Póker | Conteo de manos que suman 21 |

**Ruleta.** La entrada es la apuesta `s`. Con `f` casillas favorables paga `m = (36 − f)/f` veces la apuesta y devuelve `(m + 1)·s` al ganar. Número: `f = 1`, pago 35. Color, par/impar o mitad: `f = 18`, pago 1. Docena o columna: `f = 12`, pago 2. El valor esperado de toda apuesta es `−s/37`. Pendiente de balance: un pleno con entrada 10 devolvería 360 fichas.

**Póker.** Gana la mejor categoría (trío > par > carta alta); con la misma categoría se compara el rango del par y luego la carta suelta. Pagos propuestos (por confirmar): gana 50, empata 25, pierde 0, se retira 15. Conteos con `k = 3`: trío 52, par 3744, carta alta 18304, total 22100.

**Bonus y Redención** no los elige el jugador: no son movimientos válidos, pero sí vértices del grafo. Bonus aparece solo tras una victoria en Ruleta, Bóveda o Póker, con probabilidad `p_B = min(0,20 + 0,05·r, 0,40)`. En ruina, con probabilidad `p_R` aparece Redención: si gana el blackjack, sigue desde la mesa de origen; si no, es derrota. Después de un desvío se vuelve siempre a la mesa de origen.

**Azar reproducible:** cada mesa recibe una semilla (`java.util.Random` con semilla) para que las pruebas JUnit den siempre el mismo resultado.

### Teoremas que se sustentan

- **Teorema 1:** `(A^k)[i][j]` cuenta los caminos dirigidos de longitud `k` (inducción sobre `k`; vale con ciclos).
- **Teorema 2:** corrección de Dijkstra con pesos no negativos, para decidir si con `C0` fichas existe una ruta al Jefe.
- Cada integrante además demuestra una pieza de su mesa (por ejemplo, el valor esperado de la Ruleta o `C(n, k) = P(n, k)/k!`).

## Arquitectura

**El front solo dibuja y le pregunta al dominio; nunca decide un resultado.**

| Módulo | Responsabilidad |
|---|---|
| `domain` | Reglas del juego. Java puro, **nunca importa LibGDX**. Pruebas con JUnit 5. |
| `core` | Juego 2D (Scene2D, Actions, shaders). Solo dibuja y recibe entradas. |
| `lwjgl3` | Lanzador de escritorio. |

Piezas del dominio: `Vertex` (enum), `Graph` (guarda `A` y `W`, inmutable), `GameState` (record inmutable), `Rules` (funciones puras `isValid` y `next`), una implementación de `Table` por mesa y `GameSession` como **fachada**, lo único que ve el front.

Contrato de mesa (v0 propuesto, se cierra con el equipo):

```java
public interface Table {
    TableType type();
    void start(int stake, long seed);      // stake = peso de la arista que se acaba de pagar
    TurnResult act(PlayerAction action);   // el jugador actúa: apostar, proponer código, etc.
    boolean isFinished();
    int payout();                          // fichas que recibe el jugador al terminar
}
```

`PlayerAction` y `TurnResult` tienen una variante por mesa. **No se cambian `Table` ni `GameSession` sin avisar.** El front trabaja contra un `GameSession` de prueba (stub) hasta que exista el dominio real.

**Stack:** Java 21 (toolchain de Gradle), LibGDX, Gradle 9.8.0 multimódulo, JUnit 5, Git/GitHub.

## Ejecutar

```bash
git clone <repository-url>
cd JuegoDiscreto
./gradlew :lwjgl3:run
```

La primera vez Gradle descarga dependencias y el JDK 21. En IntelliJ, ábrelo como proyecto Gradle desde la carpeta raíz. El entregable final es un `.jar` ejecutable.

## Flujo de trabajo

- `main` siempre compila y pasa las pruebas; nadie une su propio PR.
- Una rama por tarea (`feature/...`) y pull request con revisión de otra persona.
- Las reglas matemáticas se prueban **primero** con JUnit, con semilla fija cuando hay azar.
- Código y nombres en inglés; Clean Code (funciones cortas, sin números mágicos).
- Tarea terminada = compila, prueba en verde, revisada por otro, unida a `main` y explicable sin leer.

## Equipo

| Integrante | Rol | Mesa |
|---|---|---|
| Juan Esteban Infante Quintero | Arquitecto del dominio | Póker |
| Julian David Osorio Peña | Generador y QA | Bóveda y Dijkstra |
| Ricardo Esteban Cepeda Gomez | Líder de front | Ruleta |
| Emilio Esteban Molina Rozo | Documentación y entregas | Oráculo |
| Diseñadora externa | Gráficos (no programa) | — |

Bonus y Redención los construyen los cuatro juntos. Todos deben poder explicar todo el proyecto.

## Estado (28 nov 2026)

**Hecho:** repositorio y ramas, proyecto base con LibGDX y Gradle unido a `main`, reglas v0.2 y grafo documentados, y prototipo del front: `Stage` con `FitViewport` de 960×540, carta animada, texto y fichas.

**En progreso:** `CardActor`, carta que se inclina con el mouse (rotación 2D simulada). Contrato `Table`/`GameSession` y módulo `domain` (Juan).

**Siguiente:**

| Fecha | Hito |
|---|---|
| 30 nov | Pantalla de mapa sobre un `GameSession` de prueba; boceto del paño de 37 casillas |
| 3 dic | `RouletteTable` con pruebas de valor esperado |
| 5 dic | Pantallas de inicio y selección de jugador |
| 7 dic | **Avance:** inicio, selección de jugador y ruleta completa |
| 8 a 10 dic | Bonus, Redención, Oráculo, integración y Dijkstra |
| 11 dic | Código congelado |
| 14 dic | Entrega final (documento, video y jar) |

## Pendientes por decidir

- **D9:** reglas del blackjack de Redención (8 dic).
- Juego del Oráculo (camino secreto u otra variante).
- Calibrar pagos de Bóveda, Póker, Bonus y Redención, y limitar el pago del pleno de la Ruleta.
- Probabilidad `p_R` de Redención.
- Confirmar los costos 70 y 95 con las pruebas de Julián.

## Uso de IA

El equipo usa Claude y ChatGPT como apoyo cuando se atasca, para **explicar** conceptos y no para entregar el código o la demostración hecha. Todo se lee, entiende y prueba antes de unirlo, y cada integrante anota en su guía para qué usó la IA, como exige la rúbrica.