package com.graphsyndicate.core.session;

import com.graphsyndicate.core.character.CompanionReaction;
import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.character.CharacterSessionState;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.ActionResult;
import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveResult;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.StartStatus;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.StartResult;

import java.util.List;
import java.util.Objects;

/**
 * Coordinates one game through {@link GameApi} and translates its typed results into
 * {@link UiStep}s, following docs/CLAUDE_FRONTEND_HANDOFF.md. It has no LibGDX dependency, so it can
 * be tested without a window.
 *
 * <p>It never computes balances, costs or outcomes: every value comes from the session. Decisions
 * are taken on the status enums; messages are only displayed.</p>
 */
public final class SessionController {

    private final GameApi api;
    private final CharacterSessionState presentation;
    private CompanionReaction companionRoundReaction;
    private MoveStatus lastMoveStatus;
    private int acceptedEntryCost;
    private boolean finaleConsumed;
    private int lastPaidOut = UiStep.UNKNOWN_PAYOUT;

    public SessionController(GameApi api) {
        this(api, null);
    }

    public SessionController(GameApi api, CharacterDefinition character) {
        this.api = Objects.requireNonNull(api, "api");
        presentation = character == null ? null : new CharacterSessionState(character);
    }

    public CharacterDefinition character() {
        return presentation == null ? null : presentation.character();
    }

    public CharacterSessionState presentation() {
        return presentation;
    }

    public CompanionReaction companionRoundReaction() {
        return companionRoundReaction;
    }

    // Read-only queries, delegated as they are.

    public GameState state() {
        return api.getState();
    }

    public GameStatus gameStatus() {
        return api.getGameStatus();
    }

    public boolean consumeFinale() {
        if (finaleConsumed || gameStatus() == GameStatus.IN_PROGRESS) return false;
        finaleConsumed = true;
        return true;
    }

    public List<MoveOption> availableMoves() {
        return api.getAvailableMoves();
    }

    public RoundPhase roundPhase() {
        return api.getRoundPhase();
    }

    public RoundView roundView() {
        return api.getRoundView();
    }

    /** True while a paid round is waiting to start or is being played. */
    public boolean hasPendingRound() {
        RoundPhase phase = api.getRoundPhase();
        return phase == RoundPhase.READY || phase == RoundPhase.ACTIVE;
    }

    public MoveStatus lastMoveStatus() {
        return lastMoveStatus;
    }

    public int acceptedEntryCost() {
        return acceptedEntryCost;
    }

    // Commands.

    /** Map route clicked: asks the session to move to the option's destination. */
    public UiStep move(MoveOption option) {
        Objects.requireNonNull(option, "option");
        MoveResult result = api.moveTo(option.destination());
        lastMoveStatus = result.status();
        if (result.success()) {
            companionRoundReaction = null;
            acceptedEntryCost = option.cost();
            lastPaidOut = UiStep.UNKNOWN_PAYOUT;
            return UiStep.openTable(result.message());
        }
        return UiStep.stay(result.message(), null);
    }

    /**
     * Table screen shown. Starts the round only in {@code READY} (once per entry); otherwise it
     * returns the existing view so the screen can be re-entered from the map.
     */
    public UiStep enterRound() {
        return switch (api.getRoundPhase()) {
            case READY -> startRound();
            case ACTIVE -> currentViewOrMap(false);
            case FINISHED -> currentViewOrMap(true);
            case NONE -> UiStep.returnToMap(null);
        };
    }

    private UiStep startRound() {
        Vertex table = api.getState().currentVertex();
        boolean roulette = table == Vertex.ROULETTE;
        StartResult start = api.startRound();
        if (start.success()) {
            return UiStep.showRound(start.round(), null);
        }
        String reason = table == Vertex.POKER ? switch (start.status()) {
            case TABLE_ERROR -> "No se pudo iniciar el póker. Se devolvió la entrada.";
            case TABLE_UNAVAILABLE -> "La mesa de póker no está disponible.";
            case ROUND_ALREADY_ACTIVE -> "La ronda de póker ya comenzó.";
            case ROUND_ALREADY_FINISHED -> "La ronda de póker ya terminó.";
            case NOT_AT_TABLE -> "No hay una mesa de póker preparada.";
            case STARTED -> start.message();
        } : start.message();
        if (start.status() == StartStatus.TABLE_ERROR || start.status() == StartStatus.TABLE_UNAVAILABLE) {
            String message = !roulette ? reason : start.status() == StartStatus.TABLE_ERROR
                    ? "No se pudo iniciar la ruleta. Se devolvió la entrada." : "La mesa de ruleta no está disponible.";
            return UiStep.returnToMap(message);
        }
        RoundView current = api.getRoundView();
        if (current == null || current.finished()) {
            // There is no active round view to draw after the rejected start.
            return UiStep.returnToMap(reason);
        }
        return UiStep.showRound(current, reason);
    }

    private UiStep currentViewOrMap(boolean finished) {
        RoundView view = api.getRoundView();
        if (view == null) {
            return UiStep.returnToMap(null);
        }
        return finished ? UiStep.finished(view, null, lastPaidOut) : UiStep.showRound(view, null);
    }

    public boolean slotBonusReady() {
        var state = api.getState();
        return state.currentVertex() == Vertex.SLOT && state.bonusOrigin() != null
                && api.getRoundPhase() == RoundPhase.READY;
    }

    /** Action button clicked: sends exactly the action object stored in the option. */
    public UiStep act(ActionOption option) {
        Objects.requireNonNull(option, "option");
        Vertex table = api.getState().currentVertex();
        ActionResult result = api.playAction(option.action());
        String message = table != Vertex.ROULETTE ? result.message() : switch (result.status()) {
            case ACCEPTED -> null;
            case INVALID_ACTION -> "Acción de ruleta inválida.";
            case REJECTED_BY_TABLE -> "La ruleta rechazó esta acción.";
            case NO_ACTIVE_ROUND -> "No hay una ronda de ruleta activa.";
            case TABLE_ERROR -> "Falló la ruleta. Se devolvió la entrada.";
        };
        if (table == Vertex.POKER) {
            message = switch (result.status()) {
                case ACCEPTED -> result.message();
                case INVALID_ACTION -> "Acción de póker inválida.";
                case REJECTED_BY_TABLE -> "La mesa de póker rechazó esta acción.";
                case NO_ACTIVE_ROUND -> "No hay una ronda de póker activa.";
                case TABLE_ERROR -> "Falló la mesa de póker. Se devolvió la entrada.";
            };
        }
        return switch (result.status()) {
            case ACCEPTED -> {
                if (result.finished()) {
                    lastPaidOut = result.paidOut();
                    if (presentation != null) {
                        companionRoundReaction = presentation.acceptOutcome(result.round().outcome(), result.round().table());
                    }
                    yield UiStep.finished(result.round(), message, result.paidOut());
                }
                yield UiStep.showRound(result.round(), message);
            }
            case REJECTED_BY_TABLE, INVALID_ACTION -> UiStep.stay(message, result.round());
            case TABLE_ERROR, NO_ACTIVE_ROUND -> UiStep.returnToMap(message);
        };
    }
}
