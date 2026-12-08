package com.graphsyndicate.core.character;

import java.util.List;

public final class CharacterCatalog {
    public static final List<CharacterDefinition> ALL = List.of(
            new CharacterDefinition("sexpeda", "Sexpeda", "El Estratega Perezoso",
                    "Competitivo y seguro de sí mismo. Entre el código y el gimnasio, siempre busca automatizar el trabajo.",
                    "E63946", "FFD500", "Tato", List.of(
                    "Trabajar menos, pensar mejor", "¿Y si automatizamos esto?", "Eso estaba calculado",
                    "Me dio pereza calcular todas las posibilidades",
                    "No perdí, encontré una solución que no funciona",
                    "Después de esto toca gimnasio", "La próxima sí sale")),
            new CharacterDefinition("humo", "Dr. Humo", "El Analista Felino",
                    "Disciplinado, tranquilo y observador. Analiza cada posibilidad con su gato cerca.",
                    "2684FF", "F5F5F5", "Luke", List.of(
                    "Revisemos todas las posibilidades", "La matemática no falla... nosotros sí",
                    "Mi gato habría elegido mejor", "Necesito revisar el algoritmo",
                    "Por lo menos mi gato sigue creyendo en mí",
                    "Primero terminamos esto, después vamos al gimnasio", "Voy a comprobarlo otra vez")));

    private CharacterCatalog() {}
}
