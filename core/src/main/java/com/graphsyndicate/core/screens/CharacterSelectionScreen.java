package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.character.CatReaction;
import com.graphsyndicate.core.character.TatoReaction;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.character.CharacterSessionState;
import com.graphsyndicate.core.ui.CatCompanionActor;
import com.graphsyndicate.core.ui.TatoCompanionActor;
import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.CharacterPreview;
import com.graphsyndicate.core.ui.CharacterSelectionCard;
import com.graphsyndicate.core.ui.UiText;

public final class CharacterSelectionScreen extends BaseScreen {
    private final CharacterSelectionCard[] cards = new CharacterSelectionCard[CharacterCatalog.ALL.size()];
    private final CharacterPreview preview;
    private final Label name;
    private final Label title;
    private final Cell<Group> compositionCell;
    private final Label subtitle;
    private final Label description;
    private final CatCompanionActor cat;
    private final TatoCompanionActor dog;
    private final CharacterSessionState dogState;
    private final CharacterSessionState previewState;
    private CharacterDefinition selected;

    public CharacterSelectionScreen(GraphSyndicateGame game) {
        super(game);
        root.center().pad(0);
        Group composition = new Group();
        compositionCell = root.add(composition).size(1160, 644);

        preview = new CharacterPreview(game);
        preview.setBounds(580, 0, 580, 644);
        composition.addActor(preview);

        previewState = new CharacterSessionState(CharacterCatalog.ALL.get(1));
        cat = new CatCompanionActor(game, previewState, true);
        cat.setBounds(931, 35, 194, 194);
        composition.addActor(cat);
        trackCharacterActivity(previewState);
        dogState = new CharacterSessionState(CharacterCatalog.ALL.getFirst());
        dog = new TatoCompanionActor(game, dogState);
        dog.setBounds(916, 37, 215, 215);
        composition.addActor(dog);
        trackCharacterActivity(dogState);

        title = UiText.heading("ELIGE TU PERSONAJE", skin);
        title.setBounds(0, 554, 665, 62);
        composition.addActor(title);

        name = UiText.title("", skin);
        Label.LabelStyle nameStyle = new Label.LabelStyle(name.getStyle());
        nameStyle.fontColor = Color.WHITE;
        name.setStyle(nameStyle);
        name.setBounds(0, 481, 665, 67);
        composition.addActor(name);
        subtitle = UiText.heading("", skin);
        subtitle.setBounds(0, 433, 665, 46);
        composition.addActor(subtitle);
        description = UiText.wrap(UiText.body("", skin));
        description.setBounds(0, 370, 560, 62);
        composition.addActor(description);

        for (int i = 0; i < cards.length; i++) {
            int index = i;
            CharacterSelectionCard card = new CharacterSelectionCard(game, CharacterCatalog.ALL.get(i),
                    () -> choose(index, true));
            card.setPosition(i * 276f, 105f);
            cards[i] = card;
            composition.addActor(card);
        }
        CasinoButton back = new CasinoButton("Volver", CasinoButton.Variant.SECONDARY, skin,
                () -> {
                    if (!game.navigator().hasPending()) {
                        goTo(ScreenId.MAIN_MENU);
                    }
                });
        back.setBounds(0, 25, 186, 56);
        composition.addActor(back);
        CasinoButton confirm = new CasinoButton("Confirmar", CasinoButton.Variant.PRIMARY, skin,
                () -> game.startNewGame(selected));
        confirm.setBounds(305, 25, 219, 56);
        composition.addActor(confirm);
        if (!game.characterArt().available()) {
            Label notice = UiText.muted("Atlas local de personajes no disponible", skin);
            notice.setBounds(697, 294, 440, 42);
            composition.addActor(notice);
        }
        choose(0, false);
    }

    @Override
    protected void layout(boolean tall) {
        float extra = tall ? 88f : 0f;
        compositionCell.height(644 + extra);
        root.invalidateHierarchy();
        preview.setHeight(644 + extra);
        title.setY(554 + extra);
        name.setY(481 + extra);
        subtitle.setY(433 + extra);
        description.setY(370 + extra);
        for (CharacterSelectionCard card : cards) {
            card.setY(105 + extra * .55f);
        }
    }

    private void choose(int index, boolean interactive) {
        if (interactive && game.navigator().hasPending()) {
            return;
        }
        selected = CharacterCatalog.ALL.get(index);
        for (int i = 0; i < cards.length; i++) {
            cards[i].setSelected(i == index);
        }
        name.setText(selected.name());
        name.setColor(Color.valueOf(selected.trim()));
        subtitle.setText(selected.title());
        description.setText(selected.description());
        preview.show(selected, interactive);
        background.frontPalette(selected.primary(), selected.trim());
        background.companionAccent(selected.hasCat());
        cat.setVisible(selected.hasCat() && game.characterArt().available());
        dog.setVisible(!selected.hasCat() && game.characterArt().region("tato/sentado") != null);
        if (interactive) {
            game.audio().play(Cue.PROFILE_SELECT);
            if (selected.hasCat()) {
                previewState.wake();
                cat.react(CatReaction.JUMP);
            } else {
                dogState.wake();
                dog.react(TatoReaction.CARDS);
            }
        }
    }

    @Override
    public void render(float delta) {
        float elapsed = Math.min(delta, 1f / 30f);
        if (selected.hasCat()) {
            if (previewState.advance(elapsed) == CatReaction.SLEEP) {
                cat.react(CatReaction.SLEEP);
            }
        } else if (dogState.advance(elapsed) instanceof TatoReaction reaction) {
            dog.react(reaction);
        }
        super.render(delta);
    }
}
