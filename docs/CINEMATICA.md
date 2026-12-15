# Cinemáticas de Graph Syndicate

## Apertura

Después de la [presentación del logotipo](BRAND.md), la introducción dura **11,6 segundos** y se puede abrir desde **Ver historia**. El arranque respeta **Omitir introducciones**. En la escena, **Omitir**, Escape, Enter y Espacio vuelven al menú. La flecha derecha adelanta al siguiente plano.

| Plano | Tiempo | Qué se ve |
| --- | --- | --- |
| La fachada | 0–3,25 s | Entrada de latón bajo la lluvia, reflejos de neón y una invitación de cincuenta fichas. |
| El salón | 3,25–6,35 s | Cortinas que se abren hacia un salón iluminado; el subtítulo presenta el camino al Oráculo. |
| La mesa | 6,35–11,6 s | Las cartas giran y alternan cara y dorso. Rebotan las fichas y aparece el título entre humo y latón. |

Con movimiento reducido se mantienen los tres planos con composiciones fijas.

## Expulsión

La derrota global activa una escena de **6,9 segundos**. El resumen de saldo, mesas y racha se muestra al final o al pulsar **Omitir escena**. Una nueva visita al resumen de la misma partida no vuelve a reproducir la animación. Movimiento reducido y **Omitir introducciones** abren el resumen directamente.

Los guardias agarran y levantan a Sexpeda o Dr. Humo en el salón. Al cruzar al exterior se separan las hojas de la puerta. Un cambio de pose acompaña la suelta y el protagonista cruza el encuadre con una trayectoria en arco. Al aterrizar cambia de apoyo, queda sentado y se recompone mientras cierran las puertas. Los dos protagonistas tienen siete poses ilustradas cada uno distribuidas en dos hojas. La victoria activa una presentación de **7,25 segundos**. El personaje y su mascota celebran con poses de preparación, salto y festejo. El salón se ilumina, aparece la medalla del Oráculo y el título **VICTORIA** acompaña la fanfarria y las oleadas de confeti. El resumen se puede abrir al instante con **Omitir escena**.

## Recursos y reproducción

Los trece PNG nuevos de `assets/casino/cinematic` incluyen cuatro decorados, seis elementos de la apertura, dos hojas de personajes y una puerta. El arte se generó con ImageGen. Se repitió la generación de dos hojas por un fondo gris incrustado, y las versiones con canal alfa se revisaron antes de preparar los recortes. LibGDX usa las texturas compartidas del `Skin` y el reloj de las escenas para componer los planos. La música y los efectos usan el mezclador existente.

Con Java 21 y una pantalla gráfica, ejecuta `bash tools/cinematic-visual-test/run.sh`. La herramienta pierde tres rondas de ruleta en una sesión real para llegar a una derrota terminal. Comprueba arranque, menú, reapertura, omisión, partida nueva, reproducción única y movimiento reducido. Guarda las imágenes en `build/cinematic-captures`.

Las [capturas históricas de la introducción anterior](capturas/graph-syndicate/intro-1.png) se conservan como referencia.

Validado a 1024 × 768, 1280 × 720, 1366 × 768 y 1920 × 1080 con Java 21. La revisión visual amplió el encuadre de la expulsión, alineó las hojas con el vano y sustituyó la aparición translúcida de los guardias por una entrada tras la apertura. Las capturas registran a los dos protagonistas. El capturador utiliza salida de audio nula, por lo que queda pendiente escuchar los efectos y la mezcla en una partida.
