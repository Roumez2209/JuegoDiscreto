# Graph Syndicate

![Logotipo de Graph Syndicate, ficha granate y dorada con seis vértices](assets/casino/brand/horizontal.png)

[Identidad visual y presentación](docs/BRAND.md)

**Un juego de estrategia ambientado en un casino en el que las matemáticas discretas determinan cómo se juega.**

Proyecto final de **Matemáticas Discretas I** de la **Universidad Nacional de Colombia, sede Bogotá (2026-II)**, desarrollado en **Java 21, LibGDX y Gradle**.

> **La matemática es el motor del juego.** El mapa, los costos, los resultados de las mesas y las condiciones de avance se modelan mediante grafos, conjuntos, combinatoria y lógica proposicional.
>
> El lanzador de escritorio conecta el mapa, las mesas principales y los finales de partida. El bonus SLOT se puede reproducir con el lanzador de desarrollo. [Informe de auditoría](docs/CODE_REVIEW.md).

## Contenido

- [¿En qué consiste el juego?](#en-qué-consiste-el-juego)
- [Mapa y modelo matemático](#mapa-y-modelo-matemático)
- [Reglas de las mesas](#reglas-de-las-mesas)
- [Estado de partida y economía](#estado-de-partida-y-economía)
- [Arquitectura](#arquitectura)
- [Instalación y ejecución](#instalación-y-ejecución)
- [Pruebas](#pruebas)
- [Equipo y responsabilidades](#equipo-y-responsabilidades)
- [Flujo de trabajo](#flujo-de-trabajo)
- [Estado de desarrollo y decisiones pendientes](#estado-de-desarrollo-y-decisiones-pendientes)
- [Documentación y uso de IA](#documentación-y-uso-de-ia)

## ¿En qué consiste el juego?

El jugador entra a un casino con **50 tokens**. Comienza en `START` y debe elegir cómo desplazarse por un mapa de mesas, pagar sus entradas y aprovechar las recompensas de cada minijuego. Las conexiones no son libres: cada pasillo tiene un sentido y un peso, y el jugador debe contar con fichas suficientes para seguir avanzando.

El objetivo es **superar al Oráculo**, el desafío final de lógica proposicional. Para poder intentarlo, primero deberá haber **completado al menos una ronda en Ruleta, Póker y Blackjack**. Tragamonedas funciona como un bonus especial: el jugador no puede utilizarlo como atajo entre mesas.

La partida se pierde cuando, teniendo en cuenta las reglas y el estado de la partida, **ya no queda ningún movimiento voluntario legal que el jugador pueda pagar**. La evaluación no puede contar las conexiones gratuitas del bonus como posibles salidas.

**Flujo de partida**

```mermaid
flowchart TD
    A[START · 50 tokens] --> B[Entrar a una mesa accesible]
    B --> C{¿Existe arista y se puede pagar?}
    C -- No --> D[Movimiento rechazado]
    C -- Sí --> E[Descontar entrada y jugar la ronda]
    E --> F[Resolver resultado y devolver premio bruto]
    F --> G[Registrar mesa completada y actualizar estado]
    G --> H{¿Oráculo desbloqueado?}
    H -- No --> I{¿Hay movimiento legal y pagable?}
    I -- Sí --> B
    I -- No --> J[GAME OVER]
    H -- Sí --> K[Posibilidad de desafiar al Oráculo]
    K --> L{¿Se supera el desafío final?}
    L -- Sí --> M[VICTORIA]
    L -- No --> I
```

> El dominio aplica el cierre de partida y el retorno de SLOT. En el juego de escritorio, el bonus tiene un 20 % de probabilidad tras cada ronda principal elegible. La primera ronda principal después de SLOT queda excluida. [Transiciones y contabilidad de la sesión](docs/SESSION_ENDGAME.md).

## Mapa y modelo matemático

El casino se representa mediante un **grafo dirigido ponderado**:

$$G=(V,E,w), \qquad w:E\rightarrow\mathbb{N}_0$$

Los **seis vértices**, en el mismo orden del `enum Vertex`, son:

| Índice (`ordinal()`) | Vértice | Ubicación |
|---:|---|---|
| 0 | `START` | Inicio |
| 1 | `ROULETTE` | Ruleta |
| 2 | `POKER` | Póker |
| 3 | `BLACKJACK` | Blackjack |
| 4 | `ORACLE` | Oráculo |
| 5 | `SLOT` | Tragamonedas (bonus) |

Actualmente, **`|V| = 6` y `|E| = 19`**. Hay **cuatro lazos**, ubicados en Ruleta, Póker, Blackjack y Oráculo, que representan posibles repeticiones de una mesa.

### Grafo dirigido ponderado del casino

*(Las líneas continuas indican movimientos dirigidos normales con su costo en tokens; las líneas punteadas bidireccionales indican las conexiones especiales de costo `0` hacia y desde Tragamonedas).*

```mermaid
graph LR
    START((START<br/>Inicio: 50)) -->|15| ROULETTE((ROULETTE))

    ROULETTE -->|15| ROULETTE
    ROULETTE -->|25| POKER((POKER))
    ROULETTE -->|20| BLACKJACK((BLACKJACK))

    POKER -->|25| POKER
    POKER -->|15| ROULETTE
    POKER -->|40| ORACLE((ORACLE))

    BLACKJACK -->|20| BLACKJACK
    BLACKJACK -->|15| ROULETTE
    BLACKJACK -->|40| ORACLE

    ORACLE -->|40| ORACLE
    ORACLE -->|25| POKER
    ORACLE -->|20| BLACKJACK

    SLOT((SLOT<br/>Bonus)) <-.->|0| ROULETTE
    SLOT <-.->|0| POKER
    SLOT <-.->|0| BLACKJACK
```

### Matrices

Usamos una **matriz de pesos `W`** con **filas = origen** y **columnas = destino**. Para una arista ausente se utiliza `-1` en código (equivalente a `∞` en los apuntes matemáticos), porque una casilla con valor `0` **sí puede representar una arista real sin costo**.

- `W[i][j] == -1` (`∞`): no existe arista.
- `W[i][j] == 0`: existe una arista de costo cero.
- `W[i][j] > 0`: existe una arista con el costo indicado.

#### Matriz de adyacencia (`A`)

Indica con `1` las conexiones existentes y con `0` las ausentes:

| Origen \ Destino | `START` | `ROULETTE` | `POKER` | `BLACKJACK` | `ORACLE` | `SLOT` |
|---|:---:|:---:|:---:|:---:|:---:|:---:|
| **`START`** | 0 | 1 | 0 | 0 | 0 | 0 |
| **`ROULETTE`** | 0 | 1 | 1 | 1 | 0 | 1 |
| **`POKER`** | 0 | 1 | 1 | 0 | 1 | 1 |
| **`BLACKJACK`** | 0 | 1 | 0 | 1 | 1 | 1 |
| **`ORACLE`** | 0 | 0 | 1 | 1 | 1 | 0 |
| **`SLOT`** | 0 | 1 | 1 | 1 | 0 | 0 |

#### Matriz de pesos (`W`)

Muestra los costos de desplazamiento entre vértices (`∞` equivale a `-1` en `Graph.java`):

| Origen \ Destino | `START` | `ROULETTE` | `POKER` | `BLACKJACK` | `ORACLE` | `SLOT` |
|---|:---:|:---:|:---:|:---:|:---:|:---:|
| **`START`** | ∞ | 15 | ∞ | ∞ | ∞ | ∞ |
| **`ROULETTE`** | ∞ | 15 | 25 | 20 | ∞ | 0 |
| **`POKER`** | ∞ | 15 | 25 | ∞ | 40 | 0 |
| **`BLACKJACK`** | ∞ | 15 | ∞ | 20 | 40 | 0 |
| **`ORACLE`** | ∞ | ∞ | 25 | 20 | 40 | ∞ |
| **`SLOT`** | ∞ | 0 | 0 | 0 | ∞ | ∞ |

**No guardamos una segunda matriz de adyacencia en memoria**: se puede derivar de `W` mediante `A[i][j] = 1` si `W[i][j] >= 0`, y `A[i][j] = 0` en caso contrario.

Por ejemplo, `START → ROULETTE` cuesta 15; `POKER → BLACKJACK` **no existe**; y `POKER → SLOT` cuesta cero **como arista matemática**, aunque no sea un movimiento voluntario permitido. La matriz conoce las conexiones, mientras que `GameSession` decide cuáles se pueden usar en una partida.

El cálculo de caminos mínimos con **Dijkstra** forma parte del alcance de Ricardo. El algoritmo debe distinguir entre la conectividad matemática y las reglas especiales de los movimientos jugables, particularmente las aristas de `SLOT`.

## Reglas de las mesas

Los costos que figuran aquí corresponden al **modelo vigente**; algunas recompensas y mecánicas todavía están por acordarse o implementarse.

| Mesa | Entrada | Tema de Matemáticas Discretas | Responsable |
|---|---:|---|---|
| **Ruleta europea** | 15 | Conjuntos, pertenencia y probabilidad finita | Ricardo Cepeda |
| **Póker de tres cartas** | 25 | Combinatoria y orden de manos | Juan Esteban Infante |
| **Blackjack** | 20 | Estados discretos y transiciones por decisiones | Ricardo Cepeda |
| **Oráculo** | 40 | Lógica proposicional y tablas de verdad | Juan Esteban Infante |
| **Tragamonedas (`SLOT`)** | 0, solo bonus | Principio multiplicativo y clasificación de resultados | Ricardo Cepeda |

### 1. Ruleta europea

La ruleta dispone de **37 resultados**, numerados del `0` al `36`, y **49 opciones de apuesta**: 37 números individuales, 2 colores, 2 paridades, 3 docenas, 2 mitades y 3 columnas. El cero no pertenece a ninguno de los grupos de color, paridad, mitad, docena o columna.

El jugador elige una apuesta de entrada fija de **15 tokens**. Sea `F` el conjunto de casillas favorables y `f = |F|` su cantidad. La **devolución bruta** es:

$$D=\begin{cases} 36\cdot15/f, & \text{si el resultado pertenece a }F,\\ 0, & \text{si no pertenece a }F. \end{cases}$$

| Apuesta | Casillas favorables | Devolución bruta al ganar | Ganancia neta al ganar |
|---|---:|---:|---:|
| Número individual | 1 | 540 | +525 |
| Color, paridad o mitad | 18 | 30 | +15 |
| Docena o columna | 12 | 45 | +30 |

La probabilidad de acierto de una apuesta con `f` resultados favorables es `f/37`. Su valor esperado **neto** es `−15/37` tokens por apuesta, con estas reglas. Las pruebas de `RouletteRules` verifican el catálogo de 49 apuestas y la reproducción de secuencias con la misma semilla.

**Estado:** la mesa de Ruleta real ofrece las 49 apuestas y entrega el resultado y la devolución a la sesión.

### 2. Póker de tres cartas

Trabajamos con una baraja estándar de **52 cartas**, sin reposición, y una entrada fija de **25 tokens**:

1. Cada lado recibe **dos cartas propias** y se descubren **dos comunitarias**. El jugador decide **`CONTINUE`** o **`FOLD`**.
2. Si se retira (`FOLD`), la ronda termina con una devolución de **10 tokens**.
3. Si continúa, cada lado recibe **dos cartas propias más** y se descubre la **tercera comunitaria** (11 cartas en total). La casa siempre continúa.
4. Cada lado forma la **mejor mano de tres cartas** entre sus cuatro propias y las tres comunitarias, es decir, la mejor de `C(7,3) = 35` combinaciones. Las manos se comparan por categoría y desempates. No es Texas Hold'em.

**Orden de manos:** `TRIPS` (trío) > `PAIR` (par) > `HIGH CARD` (carta alta). No se consideran escalera ni color como categorías de este minijuego. El as es la carta de mayor rango. Los desempates comparan el rango relevante y, de ser necesario, las cartas restantes de mayor a menor.

| Resultado | Devolución bruta | Ganancia neta respecto a la entrada |
|---|---:|---:|
| Victoria | 50 | +25 |
| Empate | 25 | 0 |
| Derrota | 0 | −25 |
| `FOLD` | 10 | −15 |

**Bono Trío:** si la mejor mano del jugador es un trío en el enfrentamiento, se suman **25 tokens** a la devolución, gane (75), empate (50) o pierda (25). Retirarse nunca da bono.

**«¡Casi!»:** la mesa lo anuncia cuando se pierde con la misma categoría y el mismo rango principal, por ejemplo Q-Q-9 contra Q-Q-A. No cambia el premio.

La combinatoria justifica la clasificación: entre todas las manos posibles de tres cartas, un trío es mucho más raro que un par.

$$\binom{52}{3}=22\,100$$

| Categoría | Cálculo | Manos |
|---|---|---:|
| Trío | `13 × C(4,3)` | 52 |
| Par | `13 × C(4,2) × 12 × 4` | 3.744 |
| Carta alta | `C(13,3) × 4³` | 18.304 |
| **Total** | | **22.100** |

**Estado:** la mesa de Póker real reparte, evalúa y liquida la ronda, con pruebas de clasificación, pagos y bono. [Interfaz de la mesa](docs/poker-ui/README.md).

### 3. Blackjack

Entrada fija de **20 tokens**. El objetivo es alcanzar una puntuación cercana a 21 sin superarla. Durante la ronda, el jugador puede elegir **`HIT`** (pedir carta) o **`STAND`** (plantarse). Pasar de 21 supone una derrota inmediata.

La mesa real utiliza una variante básica configurable. La casa se planta en 17 suave. Los premios brutos provisionales son 40 por victoria, 20 por empate y 0 por derrota. [Reglas, matemáticas y pruebas](docs/BLACKJACK.md).

### 4. Oráculo: jefe final

El Oráculo es el desafío de **lógica proposicional** del juego. Para acceder, el jugador debe haber **completado una ronda** en cada una de estas tres mesas: `ROULETTE`, `POKER` y `BLACKJACK`; **entrar a una mesa sin jugarla no cuenta**.

El costo de entrada es de **40 tokens**. El jugador resuelve un caso del casino asignando Sí o No a cada proposición de una fórmula reproducible. Toda asignación que haga verdadera la fórmula otorga la **victoria de la partida**.

La aplicación de escritorio usa `CasinoTableFactory` y presenta el desafío real del Oráculo. Consulta el [fundamento matemático y el contrato del Oráculo](docs/ORACLE.md).

### 5. Tragamonedas: bonus `SLOT`

Tragamonedas no forma parte de los destinos voluntarios del jugador. Se activa como **evento especial de costo cero** desde una mesa principal y debe devolver al jugador **al mismo vértice de origen**, almacenado en `bonusOrigin`. No puede utilizarse como atajo gratuito para llegar a otra mesa.

El juego utiliza **tres rodillos** independientes y equiprobables con cinco símbolos por rodillo. Para un alfabeto de tamaño `n`: Si cada resultado es una terna ordenada, existen `n³` resultados. Podemos clasificarlos así:

| Tipo de resultado | Cantidad |
|---|---|
| Tres símbolos iguales | `n` |
| Exactamente dos iguales | `3n(n−1)` |
| Tres símbolos distintos | `n(n−1)(n−2)` |

La suma es `n³`, como debe ocurrir por el principio multiplicativo.

Con cinco símbolos hay 125 ternas. Cinco pagan 60 fichas, 60 pagan 15 fichas y 60 pagan cero. La activación en una partida normal tiene un 20 % de probabilidad tras cada ronda principal. [Reglas y captura de SLOT](docs/SLOT.md).

## Estado de partida y economía

Representamos la sesión matemáticamente como:

$$S=(u,C,M,o,r)$$

| Símbolo | Representa | Implementación Java prevista |
|---|---|---|
| `u` | Vértice actual | `GameSession.currentVertex` |
| `C` | Saldo de tokens | `Player.getTokens()` |
| `M` | Conjunto de mesas completadas | `EnumSet<Vertex> playedTables` |
| `o` | Origen del bonus, si existe | `bonusOrigin` |
| `r` | Racha de victorias | `winStreak` |

Estado inicial: **`START`, 50 tokens, conjunto vacío, `bonusOrigin = null`, racha 0**. Por ahora existe un solo personaje, llamado **Tralalerito Fiu Fiu**.

La sesión debe encargarse de validar los movimientos, cobrar las entradas **una sola vez**, ejecutar o coordinar las rondas, acreditar los premios **una sola vez** y actualizar el estado. Las mesas calculan una **devolución bruta** `D`, no la ganancia neta. Con una entrada `s`:

$$C_{\text{después}}=C_{\text{antes}}-s+D$$

Las transiciones deben conservar el invariante **`C ≥ 0`**. El conjunto `M` se actualiza **cuando termina una ronda**, no cuando el jugador se desplaza a una mesa. La racha también se calcula después de conocer el resultado, no al entrar.

`GameSession` aplica las transiciones de ronda, cobra la entrada, liquida el premio bruto y actualiza el desbloqueo del Oráculo y la racha. Cada mesa proporciona sus reglas y resultados por medio de la fábrica.

## Arquitectura

La solución usa **Gradle multimódulo**:

```text
JuegoDiscreto/
├── assets/                 # Recursos del juego
├── core/                   # Pantallas, entrada de usuario y renderizado LibGDX
├── domain/                 # Reglas, entidades y pruebas JUnit 5
│   └── src/
│       ├── main/java/com/graphsyndicate/domain/
│       └── test/java/com/graphsyndicate/domain/
├── lwjgl3/                 # Lanzador de escritorio (LWJGL3)
├── docs/                   # Documentación del modelo
├── build.gradle
├── settings.gradle
├── gradlew
└── gradlew.bat
```

| Clase o contrato | Responsabilidad |
|---|---|
| `Vertex` | Define los seis lugares del mapa mediante un `enum`. |
| `Graph` | Conserva la matriz `W`; consulta existencia y costo de aristas. |
| `Player` | Protege nombre y saldo; valida, descuenta y acredita tokens. |
| `GameApi` | Contrato que consumen las pantallas para consultar el estado, moverse e interactuar con una ronda. |
| `GameSession` | Implementa `GameApi`. Coordina movimientos, fases, cobros, devoluciones y recuperación ante fallos. |
| `GameState` | `record` que publica una fotografía del estado con `playedTables` protegido por `Set.copyOf()`. |
| `TableType` | Enumera los tipos de mesa. |
| `TableFactory` | Crea una mesa nueva del tipo solicitado por la sesión. |
| `Table` | Contrato para iniciar un minijuego, validar y ejecutar acciones, y obtener el premio bruto. |
| `InspectableTable` | Añade a `Table` una vista pública, `RoundView`, para presentar la ronda. |
| `PlayerAction` y acciones concretas | Modelan las decisiones del jugador. |
| `TurnResult` | Resume la respuesta de una acción: aceptación, finalización y mensaje. |

**Contrato actual de `Table`:**

```java
public interface Table {
    TableType type();
    void start(int stake, long seed);
    boolean isFinished();
    int payout();
    TurnResult act(PlayerAction action);
}
```

`payout()` devuelve la cantidad **bruta** de fichas otorgada al terminar la ronda. La sesión la acredita una sola vez.

Gradle conecta `core` con `domain` mediante `implementation project(':domain')`. `lwjgl3` inicia la aplicación y dispone de ambos módulos en ejecución.

El frontend usa `GameApi` para consultar rutas y enviar movimientos. La sesión comprueba en `moveTo()` si puede crear la mesa. Tras entrar, la pantalla llama a `startRound()` una vez y usa `RoundView` para dibujar y `ActionOption.action()` para enviar acciones. El dominio calcula los resultados y administra las fichas.

`TABLE_UNAVAILABLE` indica en `moveTo()` que falta la mesa. `TABLE_ERROR` identifica un fallo técnico. Si ocurre después de pagar, la sesión devuelve la entrada y restaura el vértice, la fase y la vista anteriores. Consulta las firmas y los estados en el [contrato de sesión](docs/SESSION_API_CONTRACT.md).

La arquitectura visual de `core` (navegación entre pantallas, pantalla base, tema, componentes y pantalla genérica de minijuego) se describe en [`docs/FRONTEND_ARCHITECTURE.md`](docs/FRONTEND_ARCHITECTURE.md).

## Instalación y ejecución

**Requisitos:** JDK **21**, Git y conexión a internet para descargar dependencias de Gradle en la primera ejecución. IntelliJ IDEA es opcional, pero es el entorno de desarrollo usado por el equipo.

```bash
git clone https://github.com/Roumez2209/JuegoDiscreto.git
cd JuegoDiscreto
```

**Windows (PowerShell):**

```powershell
.\gradlew.bat :lwjgl3:run
```

**Linux o macOS:**

```bash
./gradlew :lwjgl3:run
```

Para compilar todos los módulos:

```powershell
.\gradlew.bat build
```

Para generar el JAR de escritorio:

```powershell
.\gradlew.bat :lwjgl3:jar
```

El **Gradle Wrapper** instala o reutiliza la versión de Gradle declarada por el proyecto.

## Acceso directo a minijuegos

Usa `-PdebugTable` con `ORACLE`, `POKER`, `BLACKJACK`, `ROULETTE` o `SLOT`.

```bash
./gradlew lwjgl3:run -PdebugTable=ORACLE -Pseed=123
```

La sesión parte con 1000 fichas antes de pagar la entrada del grafo. El Oráculo se abre con
las tres mesas principales completadas. SLOT se abre como bonus gratuito tras liquidar una
tirada de Ruleta. En el bonus, un par paga 15 fichas y tres símbolos iguales pagan 60.

**F5** restaura la sesión con la misma semilla. **F6** restaura la sesión con una semilla nueva.
El indicador **DEBUG** aparece durante toda la ejecución. La semilla activa se imprime en la
consola y, si se omite `-Pseed`, la semilla inicial se elige al azar. El historial de ruleta
de esta ejecución vive en memoria.

## Pruebas

Usamos **JUnit 5** para validar reglas del módulo `domain` sin depender de las pantallas.

```powershell
# Todas las pruebas del módulo domain
.\gradlew.bat :domain:test

# Todas las pruebas configuradas en el proyecto
.\gradlew.bat test

# Una clase de pruebas concreta
.\gradlew.bat :domain:test --tests "com.graphsyndicate.domain.GraphTest"
```

En Linux/macOS se reemplaza `gradlew.bat` por `./gradlew`. Para lógica con azar se utilizarán **semillas fijas** y casos límite reproducibles.

**Cobertura funcional reportada durante el desarrollo:**

- `GraphTest`: **6 pruebas** aprobadas (modelo del grafo integrado en `main`).
- `PlayerTest`: **11 pruebas** aprobadas (trabajo del PR #5).
- `GameSessionTest`: **11 pruebas** aprobadas (movimientos básicos del PR #5).

Esas cifras reflejan ejecuciones realizadas por el equipo durante el desarrollo; **no constituyen un reporte de CI ni garantizan cobertura completa del sistema**.

## Equipo y responsabilidades

El equipo de desarrollo está conformado actualmente por **dos integrantes**:

| Integrante | Responsabilidades principales |
|---|---|
| **Juan Esteban Infante Quintero** | Arquitectura del dominio; `Vertex`, `Graph`, `Player`, `GameSession`, `GameState`; reglas centrales de cobros y premios; API Java para frontend; Póker; Oráculo; integración y pruebas de sus componentes. |
| **Ricardo Esteban Cepeda Gómez** | Ruleta europea y pruebas de sus 49 apuestas; Blackjack; Tragamonedas/bonus; Dijkstra y validación de rutas; integración y pruebas de sus componentes. |

**Ambos** revisan las reglas matemáticas, integran los módulos, prueban el ejecutable, preparan la sustentación y graban el video de presentación. El frontend de LibGDX se desarrolla **con apoyo de Claude**, bajo revisión de ambos integrantes; Claude también asistirá en la **edición** del video. Las decisiones técnicas y el código integrado son responsabilidad del equipo.

## Flujo de trabajo

Usamos **GitHub Flow** y revisiones por Pull Request:

1. Partir de `main` actualizado y crear una rama por tarea (`feature/...` o `docs/...`).
2. Realizar commits pequeños con mensajes descriptivos.
3. Ejecutar pruebas y comprobar que el módulo compila.
4. Abrir un Pull Request hacia `main` y solicitar revisión al otro integrante.
5. Fusionar únicamente después de revisar los cambios y verificar las pruebas.

Las convenciones detalladas se encuentran en [`CONTRIBUTING.md`](CONTRIBUTING.md). No realizamos cambios directos a `main` para evitar perder trazabilidad.

## Estado de desarrollo y decisiones pendientes

El lanzador normal utiliza Ruleta europea, Póker de tres cartas, Blackjack y Oráculo. Para llegar al Oráculo hay que completar las tres primeras mesas y pagar su arista desde Póker, Blackjack o el lazo de Oráculo si se repite el desafío. La victoria requiere resolver el acertijo. La partida termina en derrota cuando se agotan las rutas voluntarias legales y pagables y la sesión carece de rondas pendientes.

SLOT comparte la misma mesa de dominio entre el juego y el acceso de desarrollo. El juego normal evalúa una probabilidad del 20 % tras liquidar Ruleta, Póker o Blackjack. El mapa consulta aristas directas y no implementa búsqueda de rutas mínimas con Dijkstra.

Consulta la [auditoría](docs/CODE_REVIEW.md) y la [documentación de presentación](docs/CASINO_PRESENTATION.md).

## Documentación y uso de IA

- [Documento general ilustrado v0.4 — Juan y Ricardo (Google Docs)](https://docs.google.com/document/d/1eSowQ-JDRGCQDSpP3YRmvLgJXDIJTZ852XeDa4NlpOw/edit)
- [Documentación en PDF (Google Drive)](https://drive.google.com/file/d/1PmG4TRLq64BhhoL1kjPgZ-4uWwo1Maz7/view)
- [Repositorio del proyecto](https://github.com/Roumez2209/JuegoDiscreto)

ChatGPT y Claude se utilizan como **herramientas de apoyo** para aprender, documentar, diseñar, probar y desarrollar componentes. El equipo revisa, comprende y valida cualquier aporte antes de incorporarlo. Todo el proyecto debe poder ser explicado y sustentado por sus integrantes. La arquitectura visual de `core` fue implementada con Claude Code a partir de un plan aprobado por el equipo; el detalle está en la sección de uso de IA de [`docs/FRONTEND_ARCHITECTURE.md`](docs/FRONTEND_ARCHITECTURE.md).

---

*Graph Syndicate — Universidad Nacional de Colombia · Matemáticas Discretas I · 2026-II.*
````[cite: 1, 2, 3, 4]
