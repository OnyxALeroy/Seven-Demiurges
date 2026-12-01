package com.onyxleroy.sevendemiurges.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.onyxleroy.sevendemiurges.battle.BattleEntity;
import com.onyxleroy.sevendemiurges.battle.BattleManager;
import com.onyxleroy.sevendemiurges.data.BattleData;
import com.onyxleroy.sevendemiurges.battle.ui.BattleHud;
import com.onyxleroy.sevendemiurges.battle.ui.BattleSkin;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BattleScreen implements Screen, InputProcessor {
    private final Supplier<BattleData> battleFactory;
    private final Runnable onReturn;
    private final Consumer<BattleManager.BattleResult> onBattleEnded;

    private Skin skin;
    private Stage stage;
    private BattleManager manager;
    private BattleHud hud;
    private boolean resultReported;

    public BattleScreen(Supplier<BattleData> battleFactory, Runnable onReturn) {
        this(battleFactory, onReturn, result -> {});
    }

    public BattleScreen(Supplier<BattleData> battleFactory, Runnable onReturn,
                        Consumer<BattleManager.BattleResult> onBattleEnded) {
        this.battleFactory = Objects.requireNonNull(battleFactory, "battleFactory");
        this.onReturn = Objects.requireNonNull(onReturn, "onReturn");
        this.onBattleEnded = Objects.requireNonNull(onBattleEnded, "onBattleEnded");
    }

    @Override
    public void show() {
        skin = BattleSkin.create();
        stage = new Stage(new ScreenViewport());
        startBattle();
        Gdx.input.setInputProcessor(this);
    }

    private void startBattle() {
        manager = new BattleManager(Objects.requireNonNull(battleFactory.get(), "battleFactory result"));
        manager.startBattle();
        bindTimingKeys();

        hud = new BattleHud(skin, manager);
        stage.getRoot().clearChildren();
        stage.addActor(hud);
        resultReported = false;
    }

    private void bindTimingKeys() {
        List<BattleEntity> party = manager.getData().getParty();
        int[] keys = BattleHud.TIMING_KEYS;
        for (int i = 0; i < party.size() && i < keys.length; i++) {
            manager.getInput().bind(keys[i], party.get(i));
        }
    }

    @Override
    public void render(float delta) {
        manager.update(delta);
        hud.refresh();

        ScreenUtils.clear(0.03f, 0.04f, 0.06f, 1f);
        stage.act(delta);
        stage.draw();

        if (manager.hasEnded() && !resultReported) {
            resultReported = true;
            onBattleEnded.accept(manager.getResult());
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0 || stage == null) return;
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {
        // Invoked when your application is paused.
    }

    @Override
    public void resume() {
        // Invoked when your application is resumed after pause.
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == this) {
            Gdx.input.setInputProcessor(null);
        }
        disposeResources();
    }

    @Override
    public void dispose() {
        disposeResources();
    }

    private void disposeResources() {
        if (stage != null) stage.dispose();
        stage = null;
        if (skin != null) skin.dispose();
        skin = null;
        hud = null;
        manager = null;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE) {
            onReturn.run();
            return true;
        }
        if (keycode == Input.Keys.R) {
            startBattle();
            return true;
        }
        return hud != null && hud.handleKeyDown(keycode);
    }

    @Override
    public boolean keyUp(int keycode) {
        return false;
    }

    @Override
    public boolean keyTyped(char character) {
        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        return false;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        return false;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        return false;
    }
}
