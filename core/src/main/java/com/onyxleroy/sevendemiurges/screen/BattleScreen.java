package com.onyxleroy.sevendemiurges.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.onyxleroy.sevendemiurges.battle.BattleEntity;
import com.onyxleroy.sevendemiurges.battle.BattleFactory;
import com.onyxleroy.sevendemiurges.battle.BattleManager;
import com.onyxleroy.sevendemiurges.battle.ui.BattleHud;
import com.onyxleroy.sevendemiurges.battle.ui.BattleSkin;

import java.util.List;

public class BattleScreen implements Screen, InputProcessor {
    private Skin skin;
    private Stage stage;
    private BattleManager manager;
    private BattleHud hud;

    @Override
    public void show() {
        skin = BattleSkin.create();
        manager = new BattleManager(BattleFactory.createDefaultBattle());
        manager.startBattle();
        bindTimingKeys();

        stage = new Stage(new ScreenViewport());
        hud = new BattleHud(skin, manager);
        stage.addActor(hud);
        Gdx.input.setInputProcessor(this);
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
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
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
    }

    @Override
    public void dispose() {
        if (stage != null) stage.dispose();
        if (skin != null) skin.dispose();
    }

    @Override
    public boolean keyDown(int keycode) {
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
