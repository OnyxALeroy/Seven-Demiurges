package com.onyxleroy.sevendemiurges.battle.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

/** Skin minimal construit à la volée, sans dépendre d'assets externes. */
public final class BattleSkin {
    private BattleSkin() {}

    public static Skin create() {
        Skin skin = new Skin();
        BitmapFont font = new BitmapFont();
        font.getData().setScale(1.25f);
        skin.add("font", font, BitmapFont.class);

        skin.add("default", new Label.LabelStyle(font, Color.WHITE), Label.LabelStyle.class);
        skin.add("highlight", new Label.LabelStyle(font, new Color(0.4f, 0.85f, 1f, 1f)), Label.LabelStyle.class);
        skin.add("disabled", new Label.LabelStyle(font, Color.GRAY), Label.LabelStyle.class);

        skin.add("white", Color.WHITE, Color.class);
        skin.add("highlightColor", new Color(0.4f, 0.85f, 1f, 1f), Color.class);
        skin.add("disabledColor", Color.GRAY, Color.class);
        skin.add("partyColor", new Color(0.35f, 0.78f, 1f, 1f), Color.class);
        skin.add("enemyColor", new Color(1f, 0.52f, 0.38f, 1f), Color.class);
        skin.add("healColor", new Color(0.38f, 0.88f, 0.58f, 1f), Color.class);
        skin.add("gridColor", new Color(0.32f, 0.38f, 0.46f, 0.72f), Color.class);
        skin.add("rowColor", new Color(0.12f, 0.15f, 0.2f, 0.78f), Color.class);
        skin.add("windowColor", new Color(0.28f, 0.68f, 0.94f, 0.25f), Color.class);
        skin.add("perfectWindowColor", new Color(1f, 0.78f, 0.28f, 0.42f), Color.class);
        skin.add("cursorColor", new Color(0.94f, 0.96f, 1f, 1f), Color.class);
        skin.add("successColor", new Color(0.48f, 0.95f, 0.62f, 1f), Color.class);
        skin.add("warningColor", new Color(1f, 0.72f, 0.35f, 1f), Color.class);
        skin.add("panelColor", new Color(0.07f, 0.09f, 0.13f, 0.98f), Color.class);

        skin.add("panel", colorDrawable(skin, new Color(0.05f, 0.06f, 0.08f, 0.94f)), Drawable.class);
        skin.add("timelinePixel", whitePixelDrawable(skin), Drawable.class);
        return skin;
    }

    private static Drawable colorDrawable(Skin skin, Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        skin.add("panelTexture", texture, Texture.class);
        return new TextureRegionDrawable(new TextureRegion(texture));
    }

    private static Drawable whitePixelDrawable(Skin skin) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        skin.add("timelinePixelTexture", texture, Texture.class);
        return new TextureRegionDrawable(new TextureRegion(texture));
    }
}
