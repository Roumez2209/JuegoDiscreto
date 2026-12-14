# Cinco casos reproducibles del Oráculo

## La caja fuerte · Semilla 0

Alguien abrió la caja fuerte del casino. Reconstruye lo sucedido.

- **A** ¿el guardia estaba distraído?
- **B** ¿el crupier tomó la llave?
- **C** ¿la caja fuerte se abrió?
- **D** ¿la alarma estaba encendida?

1. Si el guardia estaba distraído, el crupier tomó la llave. `(A → B)`
2. Si el crupier tomó la llave, la caja fuerte se abrió. `(B → C)`
3. La caja fuerte se abrió. `C`
4. El guardia estaba distraído o la alarma estaba encendida, pero no ambas cosas. `(A ⊕ D)`
5. La alarma estaba apagada. `¬D`

**Solución** · A = Sí, B = Sí, C = Sí, D = No

## El secreto del casino · Semilla 1

El inventario menciona un plano que nadie recuerda haber visto.

- **A** ¿la gerente abrió el cajón?
- **B** ¿el plano estaba en el archivo?
- **C** ¿el guardia vio el plano?

1. La gerente no abrió el cajón. `¬A`
2. La gerente no abrió el cajón o el plano estaba en el archivo, pero no ambas cosas. `(¬A ⊕ B)`
3. El plano no estaba en el archivo o el guardia vio el plano, pero no ambas cosas. `(¬B ⊕ C)`

**Solución** · A = No, B = No, C = No

## La carta desaparecida · Semilla 42

Falta una carta antes de abrir la mesa.

- **A** ¿la cámara registró el reparto?
- **B** ¿el rival vio la carta?
- **C** ¿el crupier revisó la bandeja?
- **D** ¿la reina seguía en la baraja?

1. Si el crupier revisó la bandeja, la reina no seguía en la baraja. `(C → ¬D)`
2. La cámara no registró el reparto. `¬A`
3. Si la cámara no registró el reparto, el rival vio la carta. `(¬A → B)`
4. Si el rival vio la carta, el crupier revisó la bandeja. `(B → C)`

**Solución** · A = No, B = Sí, C = Sí, D = No

## El guardia sospechoso · Semilla 73

El registro de vigilancia tiene una hora sin firmar.

- **A** ¿la jefa llamó al relevo?
- **B** ¿la radio estaba encendida?
- **C** ¿el guardia salió del puesto?
- **D** ¿la puerta lateral quedó abierta?
- **E** ¿el relevo anotó la hora?

1. Si la puerta lateral no quedó abierta, el relevo anotó la hora. `(¬D → E)`
2. Si el guardia salió del puesto, la puerta lateral no quedó abierta. `(C → ¬D)`
3. Si la jefa llamó al relevo, la radio no estaba encendida. `(A → ¬B)`
4. La jefa llamó al relevo. `A`
5. La radio no estaba encendida o el guardia no salió del puesto, pero no ambas cosas. `(¬B ⊕ ¬C)`

**Solución** · A = Sí, B = No, C = Sí, D = No, E = Sí

## La última apuesta · Semilla 120

Hay dos versiones sobre el cierre de la mesa.

- **A** ¿el crupier cerró la mesa?
- **B** ¿la banca aceptó la apuesta?
- **C** ¿la testigo vio la jugada?
- **D** ¿el jugador entregó las fichas?
- **E** ¿la cajera archivó el recibo?

1. La testigo no vio la jugada o el jugador no entregó las fichas, pero no ambas cosas. `(¬C ⊕ ¬D)`
2. Si la banca no aceptó la apuesta, la testigo no vio la jugada. `(¬B → ¬C)`
3. El crupier no cerró la mesa. `¬A`
4. Si el jugador entregó las fichas, la cajera archivó el recibo. `(D → E)`
5. El crupier no cerró la mesa o la banca aceptó la apuesta, pero no ambas cosas. `(¬A ⊕ B)`

**Solución** · A = No, B = No, C = No, D = Sí, E = Sí

