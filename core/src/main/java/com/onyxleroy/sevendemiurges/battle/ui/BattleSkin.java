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
        font.getData().setScale(1.1f);
        skin.add("font", font, BitmapFont.class);

        skin.add("default", new Label.LabelStyle(font, Color.WHITE), Label.LabelStyle.class);
        skin.add("highlight", new Label.LabelStyle(font, new Color(0.4f, 0.85f, 1f, 1f)), Label.LabelStyle.class);
        skin.add("disabled", new Label.LabelStyle(font, Color.GRAY), Label.LabelStyle.class);

        skin.add("white", Color.WHITE, Color.class);
        skin.add("highlightColor", new Color(0.4f, 0.85f, 1f, 1f), Color.class);
        skin.add("disabledColor", Color.GRAY, Color.class);

        skin.add("panel", colorDrawable(skin, new Color(0.05f, 0.06f, 0.08f, 0.94f)), Drawable.class);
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
}
