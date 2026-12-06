package com.graphsyndicate.core.ui;

import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.map.Vertex;

/**
 * Short Spanish labels for domain enums. Presentation only: the meaning of each code is the one
 * documented in docs/SESSION_API_CONTRACT.md; no rule is evaluated here.
 */
public final class DisplayText {

    private DisplayText() {
    }

    public static String vertex(Vertex vertex) {
        return switch (vertex) {
            case START -> "Inicio";
            case ROULETTE -> "Ruleta";
            case POKER -> "Póker";
            case BLACKJACK -> "Blackjack";
            case ORACLE -> "Oráculo";
            case SLOT -> "Tragamonedas";
        };
    }

    public static String moveReason(MoveStatus status) {
        return switch (status) {
            case SUCCESS -> "Disponible";
            case NO_EDGE -> "Sin conexión";
            case INSUFFICIENT_TOKENS -> "Fichas insuficientes";
            case BONUS_NOT_ALLOWED -> "Solo como bonus";
            case INVALID_DESTINATION -> "Destino inválido";
            case ORACLE_LOCKED -> "Oráculo bloqueado";
            case ROUND_NOT_STARTED -> "Hay una ronda pagada sin iniciar";
            case ROUND_IN_PROGRESS -> "Hay una ronda en curso";
            case TABLE_UNAVAILABLE -> "Mesa no disponible";
            case TABLE_ERROR -> "Error al preparar la mesa";
        };
    }

    public static String phase(RoundPhase phase) {
        return switch (phase) {
            case NONE -> "Sin ronda";
            case READY -> "Entrada pagada";
            case ACTIVE -> "Ronda en curso";
            case FINISHED -> "Ronda terminada";
        };
    }

    public static String outcome(RoundOutcome outcome) {
        return switch (outcome) {
            case PENDING -> "En juego";
            case WON -> "¡Ganaste la ronda!";
            case LOST -> "Perdiste la ronda";
            case DRAW -> "Empate";
            case FOLD -> "Te retiraste";
            case DEMO -> "Ronda de demostración";
        };
    }

    public static String gameStatus(GameStatus status) {
        return switch (status) {
            case IN_PROGRESS -> "Partida en curso";
            case WON -> "¡Victoria!";
            case LOST -> "Fin de la partida";
        };
    }
}
