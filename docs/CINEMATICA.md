# Introducción de Graph Syndicate

La introducción de 35 segundos arranca antes del menú. También se puede abrir desde **Ver historia**. **Omitir**, Escape, Enter y Espacio vuelven al menú. La flecha derecha avanza al siguiente tramo.

1. Sexpeda y Dr. Humo cruzan una calle lluviosa con Tato y Luke. Los edificios tienen dos velocidades de desplazamiento y las ventanas cambian de luz.
2. La invitación crece sobre la calle y revela las condiciones. Dr. Humo duda de quién dejó la carta.
3. Se enciende el letrero de la entrada y se separan las hojas de la puerta.
4. El crupier presenta las tres mesas mientras caen fichas sobre el mostrador.
5. El Oráculo aparece entre cortinas. Cede la luz del salón, pulsa la esfera y se cierran las puertas.
6. El logo del juego aparece entre partículas, cartas y fichas.

La pantalla usa los sprites compartidos del casino y compone las capas de calle, invitación y puertas en LibGDX. La música usa los fundidos de AudioManager y los efectos pasan por el volumen de la aplicación. La pantalla carece de dependencias de la sesión y la transición al menú usa el flujo normal de navegación.

Las capturas se reproducen con `bash tools/poker-visual-test/run.sh` desde una sesión gráfica. Se guardan en `build/poker-captures`.

## Capturas

1. [Una noche cualquiera](capturas/graph-syndicate/intro-1.png)
2. [La invitación](capturas/graph-syndicate/intro-2.png)
3. [El casino](capturas/graph-syndicate/intro-3.png)
4. [Las reglas de la casa](capturas/graph-syndicate/intro-4.png)
5. [El Oráculo](capturas/graph-syndicate/intro-5.png)
6. [Graph Syndicate](capturas/graph-syndicate/intro-6.png)
