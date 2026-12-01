package com.onyxleroy.sevendemiurges.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.onyxleroy.sevendemiurges.battle.BattleFactory;
import com.onyxleroy.sevendemiurges.data.MapData;
import com.onyxleroy.sevendemiurges.world.MapLayerType;
import com.onyxleroy.sevendemiurges.world.TilesetManager;
import com.onyxleroy.sevendemiurges.world.WorldMap;

/** First screen of the application. Displayed after the application is created. */
public class FirstScreen implements Screen {
    private SpriteBatch batch;
    private OrthographicCamera camera;
    private BitmapFont hintFont;
    private TiledMap tiledMap;
    private OrthogonalTiledMapRenderer mapRenderer;

    private final TilesetManager tilesetManager = new TilesetManager();
    private WorldMap worldMap;

    private static final int[][] DEFAULT_BACKGROUND = {
        {1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
        {1, 0, 0, 0, 0, 0, 0, 0, 0, 1},
        {1, 0, 0, 1, 1, 0, 0, 0, 0, 1},
        {1, 0, 0, 1, 1, 0, 0, 0, 0, 1},
        {1, 0, 0, 0, 0, 0, 0, 0, 0, 1},
        {1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
    };

    @Override
    public void show() {
        batch = new SpriteBatch();
        camera = new OrthographicCamera();
        camera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        hintFont = new BitmapFont();

        MapData mapData = new MapData();
        mapData.tilesetPath = "tilesets/red.png";
        mapData.layers.put(MapLayerType.BACKGROUND, DEFAULT_BACKGROUND);

        worldMap = new WorldMap(tilesetManager);
        worldMap.setData(mapData);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            Game game = (Game) Gdx.app.getApplicationListener();
            game.setScreen(new BattleScreen(
                BattleFactory::createDefaultBattle,
                () -> game.setScreen(this)));
            return;
        }

        ScreenUtils.clear(0, 0, 0, 1);
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        worldMap.render(batch, 0.0f, 0.0f);
        hintFont.setColor(Color.WHITE);
        hintFont.draw(batch, "Appuie sur B pour lancer un combat", 16f, Gdx.graphics.getHeight() - 16f);
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0 || camera == null) return;
        // Adjust the camera if the player resizes the window
        camera.setToOrtho(false, width, height);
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
        disposeResources();
    }

    @Override
    public void dispose() {
        disposeResources();
    }

    private void disposeResources() {
        if (hintFont != null) hintFont.dispose();
        hintFont = null;
        if (batch != null) batch.dispose();
        batch = null;
        if (tiledMap != null) tiledMap.dispose();
        tiledMap = null;
        tilesetManager.dispose();
        if (mapRenderer != null) mapRenderer.dispose();
        mapRenderer = null;
        worldMap = null;
        camera = null;
    }
}
