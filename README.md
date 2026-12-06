# Graph Syndicate

**Un juego de estrategia ambientado en un casino en el que las matemáticas discretas determinan cómo se juega.**

Proyecto final de **Matemáticas Discretas I** de la **Universidad Nacional de Colombia, sede Bogotá (2026-II)**, desarrollado en **Java 21, LibGDX y Gradle**.

> **La matemática es el motor del juego.** El mapa, los costos, los resultados de las mesas y las condiciones de avance se modelan mediante grafos, conjuntos, combinatoria y lógica proposicional.
>
> **Estado del proyecto:** en desarrollo. Este README recoge el **modelo vigente de seis vértices** y diferencia expresamente lo implementado de lo pendiente. No representa una versión final jugable.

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

**Flujo general previsto:**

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

> El diagrama incluye el comportamiento objetivo de fin de partida. S1-06 incorpora las rondas activas y el desbloqueo de Oráculo. La activación del bonus y el cierre de partida quedan para tareas posteriores.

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

**Estado:** `RouletteRules` implementa las reglas, la generación de resultados, el catálogo de 49 apuestas y el cálculo de la devolución. Su integración en una `RouletteTable` real sigue pendiente.

### 2. Póker de tres cartas

Trabajamos con una baraja estándar de **52 cartas**, sin reposición, y una entrada fija de **25 tokens**:

1. El jugador recibe **dos cartas** y decide **`CONTINUE`** o **`FOLD`**.
2. Si se retira (`FOLD`), la ronda termina con una devolución de **10 tokens**.
3. Si continúa, recibe una **tercera carta**. La casa juega su mano de tres cartas y, por ahora, siempre continúa.
4. Se comparan las manos de acuerdo con las categorías y los desempates.

**Orden de manos:** `TRIPS` (trío) > `PAIR` (par) > `HIGH CARD` (carta alta). No se consideran escalera ni color como categorías de este minijuego. El as es la carta de mayor rango. Los desempates comparan el rango relevante y, de ser necesario, las cartas restantes de mayor a menor.

| Resultado | Devolución bruta | Ganancia neta respecto a la entrada |
|---|---:|---:|
| Victoria | 50 | +25 |
| Empate | 25 | 0 |
| Derrota | 0 | −25 |
| `FOLD` | 10 | −15 |

La combinatoria justifica la clasificación de manos de tres cartas:

$$\binom{52}{3}=22\,100$$

| Categoría | Cálculo | Manos |
|---|---|---:|
| Trío | `13 × C(4,3)` | 52 |
| Par | `13 × C(4,2) × 12 × 4` | 3.744 |
| Carta alta | `C(13,3) × 4³` | 18.304 |
| **Total** | | **22.100** |

**Estado:** contrato de acciones `PokerAction` disponible; lógica completa, distribución de cartas y pruebas de clasificación pendientes.

### 3. Blackjack

Entrada fija de **20 tokens**. El objetivo es alcanzar una puntuación cercana a 21 sin superarla. Durante la ronda, el jugador puede elegir **`HIT`** (pedir carta) o **`STAND`** (plantarse). Pasar de 21 supone una derrota inmediata.

**Todavía debemos cerrar** antes de implementarlo: tratamiento de ases, comportamiento de la casa, definición de empate y pagos brutos definitivos. Las pruebas cubrirán manos límite, secuencias de decisiones y cierre correcto de la ronda.

**Estado:** diseño general acordado; reglas finales y `BlackjackTable` pendientes.

### 4. Oráculo: jefe final

El Oráculo es el desafío de **lógica proposicional** del juego. Para acceder, el jugador debe haber **completado una ronda** en cada una de estas tres mesas: `ROULETTE`, `POKER` y `BLACKJACK`; **entrar a una mesa sin jugarla no cuenta**.

El costo de entrada es de **40 tokens** y la actividad debe utilizar proposiciones, conectivos, tablas de verdad o equivalencias lógicas. La idea es que el resultado se pueda comprobar mediante reglas matemáticas, no mediante una respuesta arbitraria.

**Victoria de la partida:** superar el desafío final del Oráculo. Aún no hemos cerrado la cantidad de ejercicios, la generación de expresiones, el criterio exacto de éxito o las devoluciones en caso de fallo.

**Estado:** concepto y requisito de desbloqueo definidos; mecánica y lógica pendientes.

### 5. Tragamonedas: bonus `SLOT`

Tragamonedas no forma parte de los destinos voluntarios del jugador. Se activa como **evento especial de costo cero** desde una mesa principal y debe devolver al jugador **al mismo vértice de origen**, almacenado en `bonusOrigin`. No puede utilizarse como atajo gratuito para llegar a otra mesa.

El modelo propuesto utiliza **tres rodillos** y `n` símbolos posibles por rodillo. Si cada resultado es una terna ordenada, existen `n³` resultados. Podemos clasificarlos así:

| Tipo de resultado | Cantidad |
|---|---|
| Tres símbolos iguales | `n` |
| Exactamente dos iguales | `3n(n−1)` |
| Tres símbolos distintos | `n(n−1)(n−2)` |

La suma es `n³`, como debe ocurrir por el principio multiplicativo.

**Pendiente de confirmar:** cantidad de símbolos, probabilidades reales, tabla de premios y mecanismo de activación. La antigua propuesta `p = min(0,20 + 0,05·r, 0,40)` todavía **no es una regla definitiva**.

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

En S1-06, `GameSession` aplica las transiciones de ronda, el cobro de entrada, la liquidación del premio bruto, el desbloqueo de Oráculo y la actualización de la racha. Las fábricas de mesas reales aportarán las reglas de cada juego.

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

`TABLE_UNAVAILABLE` indica en `moveTo()` que falta la mesa. `TABLE_ERROR` identifica un fallo técnico. Si ocurre después de pagar, la sesión devuelve la entrada y restaura el vértice, la fase y la vista anteriores. Consulta las firmas y los estados en el [contrato de sesión](docs/SESSION_API_CONTRACT.md) y el ejemplo de LibGDX en la [guía para Claude](docs/CLAUDE_FRONTEND_HANDOFF.md).

La arquitectura visual de `core` (navegación entre pantallas, pantalla base, tema, componentes y pantalla genérica de minijuego) se describe en [`docs/FRONTEND_ARCHITECTURE.md`](docs/FRONTEND_ARCHITECTURE.md).

## Instalación y ejecución

**Requisitos:** JDK **21**, Git y conexión a internet para descargar dependencias de Gradle en la primera ejecución. IntelliJ IDEA es opcional, pero es el entorno de desarrollo usado por el equipo.

```bash
git clone [https://github.com/cepeda2209/JuegoDiscreto.git](https://github.com/cepeda2209/JuegoDiscreto.git)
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

El proyecto incluye el **Gradle Wrapper**, por lo que no es necesario instalar Gradle globalmente. Ejecutar el lanzador **no significa todavía que exista una partida completa jugable**: el frontend y la integración con el dominio continúan en desarrollo.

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

**Estado al cierre de la Etapa 4 de S1-06.**

| Componente | Situación |
|---|---|
| Configuración Gradle + LibGDX + módulos | Integrada en `main` ([PR #1](https://github.com/cepeda2209/JuegoDiscreto/pull/1), [PR #2](https://github.com/cepeda2209/JuegoDiscreto/pull/2)) |
| Contratos `Table`, `PlayerAction`, `TurnResult` | Integrados en `main` ([PR #3](https://github.com/cepeda2209/JuegoDiscreto/pull/3)) |
| `Vertex`, `Graph`, matriz W y pruebas | Integrados en `main` ([PR #4](https://github.com/cepeda2209/JuegoDiscreto/pull/4)) |
| `Player`, `GameSession` básico, `GameState` y pruebas | Base integrada mediante el [PR #5](https://github.com/cepeda2209/JuegoDiscreto/pull/5) |
| API Java entre `GameSession` y las pantallas | Implementada en S1-06, con demos temporales de las cinco mesas |
| Reglas de Ruleta y catálogo de 49 apuestas | Implementados en el dominio. Queda pendiente integrarlos mediante una `RouletteTable` real. |
| Mesas reales de Póker, Blackjack, SLOT y Oráculo | Pendientes de implementar e integrar |
| Activación y retorno del bonus, fin de partida | Pendientes de implementar y probar |
| Dijkstra y pruebas de recorridos | Pendiente |
| Arquitectura visual (menú, mapa, mesa genérica, resultado, tema y componentes) | En revisión, sobre `DemoTableFactory` ([arquitectura](docs/FRONTEND_ARCHITECTURE.md)) |
| Pantallas definitivas de cada minijuego y empaquetado final | Pendientes |

**Decisiones que aún debemos cerrar:** reglas de la casa y pagos de Blackjack, símbolos y activación de SLOT, desafíos y recompensas del Oráculo, y condiciones de fin de partida. El contrato de la API de sesión queda listo para revisión del equipo.

## Documentación y uso de IA

- [Documento general ilustrado v0.4 — Juan y Ricardo (Google Docs)](https://docs.google.com/document/d/1eSowQ-JDRGCQDSpP3YRmvLgJXDIJTZ852XeDa4NlpOw/edit)
- [Documentación en PDF (Google Drive)](https://drive.google.com/file/d/1PmG4TRLq64BhhoL1kjPgZ-4uWwo1Maz7/view)
- [Repositorio del proyecto](https://github.com/cepeda2209/JuegoDiscreto)

ChatGPT y Claude se utilizan como **herramientas de apoyo** para aprender, documentar, diseñar, probar y desarrollar componentes. El equipo revisa, comprende y valida cualquier aporte antes de incorporarlo. Todo el proyecto debe poder ser explicado y sustentado por sus integrantes. La arquitectura visual de `core` fue implementada con Claude Code a partir de un plan aprobado por el equipo; el detalle está en la sección de uso de IA de [`docs/FRONTEND_ARCHITECTURE.md`](docs/FRONTEND_ARCHITECTURE.md).

---

*Graph Syndicate — Universidad Nacional de Colombia · Matemáticas Discretas I · 2026-II.*
````[cite: 1, 2, 3, 4]
