package com.onyxleroy.sevendemiurges.battle.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.onyxleroy.sevendemiurges.battle.ActionIntent;
import com.onyxleroy.sevendemiurges.battle.BattleEntity;
import com.onyxleroy.sevendemiurges.battle.BattleManager;
import com.onyxleroy.sevendemiurges.battle.BonusTier;
import com.onyxleroy.sevendemiurges.battle.TargetType;

import java.util.List;
import java.util.Locale;

/** Dessin Scene2D d'une timeline commune, une voie par combattant. */
public final class BattleTimeline extends Widget {
    private static final float HEADER_HEIGHT = 84f;
    private static final float FOOTER_HEIGHT = 66f;
    private static final float LEFT_GUTTER = 176f;
    private static final float RIGHT_GUTTER = 18f;
    private static final float MIN_ROW_HEIGHT = 32f;

    private final BattleManager manager;
    private final List<BattleEntity> entities;
    private final BitmapFont font;
    private final Drawable pixel;
    private final GlyphLayout layout = new GlyphLayout();
    private final Color batchColor = new Color();
    private final Color fontColor = new Color();

    private final Color panelColor;
    private final Color rowColor;
    private final Color alternateRowColor;
    private final Color gridColor;
    private final Color partyColor;
    private final Color enemyColor;
    private final Color healColor;
    private final Color windowColor;
    private final Color perfectWindowColor;
    private final Color cursorColor;
    private final Color activeColor;
    private final Color mutedColor;
    private final Color disabledColor;
    private final Color successColor;
    private final Color warningColor;
    private final Color selectedRowColor;
    private final Color partyLinkColor;
    private final Color enemyLinkColor;

    private List<ActionIntent> intents = List.of();
    private BattleEntity selectedActor;

    public BattleTimeline(BattleManager manager, Skin skin) {
        this.manager = manager;
        this.entities = manager.getData().getAll();
        this.font = skin.getFont("font");
        this.pixel = skin.getDrawable("timelinePixel");
        this.panelColor = skin.getColor("panelColor");
        this.rowColor = skin.getColor("rowColor");
        this.alternateRowColor = new Color(0.16f, 0.19f, 0.25f, 0.86f);
        this.gridColor = skin.getColor("gridColor");
        this.partyColor = skin.getColor("partyColor");
        this.enemyColor = skin.getColor("enemyColor");
        this.healColor = skin.getColor("healColor");
        this.windowColor = skin.getColor("windowColor");
        this.perfectWindowColor = skin.getColor("perfectWindowColor");
        this.cursorColor = skin.getColor("cursorColor");
        this.activeColor = skin.getColor("highlightColor");
        this.mutedColor = skin.getColor("disabledColor");
        this.disabledColor = skin.getColor("disabledColor");
        this.successColor = skin.getColor("successColor");
        this.warningColor = skin.getColor("warningColor");
        this.selectedRowColor = new Color(activeColor.r, activeColor.g, activeColor.b, 0.17f);
        this.partyLinkColor = new Color(partyColor.r, partyColor.g, partyColor.b, 0.42f);
        this.enemyLinkColor = new Color(enemyColor.r, enemyColor.g, enemyColor.b, 0.42f);
    }

    public void setIntents(List<ActionIntent> intents, BattleEntity selectedActor) {
        this.intents = intents;
        this.selectedActor = selectedActor;
    }

    @Override
    public float getPrefWidth() {
        return 920f;
    }

    @Override
    public float getPrefHeight() {
        return HEADER_HEIGHT + FOOTER_HEIGHT + entities.size() * MIN_ROW_HEIGHT;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float width = getWidth();
        float height = getHeight();
        float rowAreaTop = height - HEADER_HEIGHT;
        float rowAreaBottom = FOOTER_HEIGHT;
        float rowHeight = entities.isEmpty() ? 0f : (rowAreaTop - rowAreaBottom) / entities.size();
        float plotLeft = Math.min(LEFT_GUTTER, Math.max(150f, width * 0.21f));
        float plotRight = width - RIGHT_GUTTER;
        float plotWidth = Math.max(1f, plotRight - plotLeft);
        float maxTime = manager.getConfig().turnDuration();

        drawRect(batch, 0f, 0f, width, height, panelColor, parentAlpha);
        drawText(batch, "ACTIONS SUR LA TIMELINE", 2f, height - 19f,
            activeColor, parentAlpha);
        drawText(batch, "TEMPS " + formatTime(manager.getTime()) + " / " + formatTime(maxTime),
            2f, height - 45f, mutedColor, parentAlpha);

        drawRowBackgrounds(batch, width, rowAreaTop, rowHeight, parentAlpha);
        drawTimeGrid(batch, plotLeft, plotWidth, rowAreaBottom, rowAreaTop, maxTime, parentAlpha);
        drawTargetLinks(batch, plotLeft, plotWidth, maxTime, rowAreaBottom, rowHeight, parentAlpha);
        drawInputWindows(batch, plotLeft, plotWidth, maxTime, rowAreaBottom, rowHeight, parentAlpha);
        drawActionBars(batch, plotLeft, plotWidth, maxTime, rowAreaBottom, rowHeight, parentAlpha);
        drawCurrentTime(batch, plotLeft, plotWidth, maxTime, rowAreaBottom, rowAreaTop, parentAlpha);
        drawRowLabels(batch, rowAreaTop, rowHeight, parentAlpha);
        drawText(batch, "P/E: equipes  |  barre: action  |  repere: notch et temps",
            2f, 49f, mutedColor, parentAlpha);
        drawText(batch, "Bleu: fenetre  |  jaune: zone PERFECT  |  blanc: curseur",
            2f, 29f, mutedColor, parentAlpha);
        drawText(batch, "P/G/M/AI: resultat timing  |  lien vertical: cible  |  X: annulee",
            2f, 9f, mutedColor, parentAlpha);
    }

    private void drawRowBackgrounds(Batch batch, float width, float rowAreaTop,
                                    float rowHeight, float parentAlpha) {
        for (int index = 0; index < entities.size(); index++) {
            float bottom = rowAreaTop - (index + 1) * rowHeight;
            BattleEntity entity = entities.get(index);
            boolean selected = manager.getState() == BattleManager.State.PLANNING && entity == selectedActor;
            Color background = selected ? selectedRowColor : index % 2 == 0 ? rowColor : alternateRowColor;
            drawRect(batch, 2f, bottom + 2f, width - 4f, Math.max(1f, rowHeight - 4f), background, parentAlpha);
        }

        int partySize = manager.getData().getParty().size();
        if (partySize > 0 && partySize < entities.size()) {
            float dividerY = rowAreaTop - partySize * rowHeight;
            drawRect(batch, 0f, dividerY - 1f, width, 2f, gridColor, parentAlpha);
        }
    }

    private void drawTimeGrid(Batch batch, float plotLeft, float plotWidth, float rowAreaBottom,
                              float rowAreaTop, float maxTime, float parentAlpha) {
        int notches = manager.getConfig().notchesPerTurn();
        float notchDuration = manager.getConfig().notchDuration();
        drawText(batch, "NOTCH", Math.max(2f, plotLeft - 64f), rowAreaTop + 12f,
            mutedColor, parentAlpha);
        for (int index = 0; index < notches; index++) {
            float time = index * notchDuration;
            float x = timeX(plotLeft, plotWidth, time, maxTime);
            drawRect(batch, x, rowAreaBottom, 1f, rowAreaTop - rowAreaBottom, gridColor, parentAlpha);
            drawText(batch, (index + 1) + "  " + String.format(Locale.ROOT, "%.1f", time),
                x + 3f, rowAreaTop + 12f,
                mutedColor, parentAlpha);
        }

        float accrualEnd = notches * notchDuration;
        float accrualX = timeX(plotLeft, plotWidth, accrualEnd, maxTime);
        drawRect(batch, accrualX, rowAreaBottom - 1f, 1.5f, rowAreaTop - rowAreaBottom + 2f,
            activeColor, parentAlpha);
        String accrualLabel = formatTime(accrualEnd);
        layout.setText(font, accrualLabel);
        float labelX = Math.min(accrualX + 3f, getWidth() - layout.width - 3f);
        drawText(batch, accrualLabel, labelX, rowAreaTop + 12f,
            activeColor, parentAlpha);
    }

    private void drawTargetLinks(Batch batch, float plotLeft, float plotWidth, float maxTime,
                                 float rowAreaBottom, float rowHeight, float parentAlpha) {
        for (ActionIntent intent : intents) {
            int actorIndex = entities.indexOf(intent.getActor());
            int targetIndex = entities.indexOf(intent.getTarget());
            if (actorIndex < 0 || targetIndex < 0 || actorIndex == targetIndex) continue;

            float actorY = rowCenter(rowAreaBottom, rowHeight, actorIndex);
            float targetY = rowCenter(rowAreaBottom, rowHeight, targetIndex);
            float impactX = timeX(plotLeft, plotWidth,
                intent.getEndTime() + manager.getConfig().windowHalfWidth(), maxTime);
            Color linkColor = intent.getActor().isPlayerControlled() ? partyLinkColor : enemyLinkColor;
            drawRect(batch, impactX - 1f, Math.min(actorY, targetY), 2f,
                Math.abs(actorY - targetY), linkColor, parentAlpha);
            drawRect(batch, impactX - 3.5f, targetY - 3.5f, 7f, 7f, linkColor, parentAlpha);
        }
    }

    private void drawInputWindows(Batch batch, float plotLeft, float plotWidth, float maxTime,
                                  float rowAreaBottom, float rowHeight, float parentAlpha) {
        if (manager.getConfig().inputWindow() <= 0f) return;
        float halfWidth = manager.getConfig().windowHalfWidth();
        float perfectHalfWidth = halfWidth * manager.getConfig().perfectRatio();
        boolean resolving = manager.getState() == BattleManager.State.RESOLVING;

        for (ActionIntent intent : intents) {
            if (!intent.getActor().isPlayerControlled()) continue;
            int rowIndex = entities.indexOf(intent.getActor());
            if (rowIndex < 0) continue;

            float center = intent.getEndTime();
            float left = timeX(plotLeft, plotWidth, center - halfWidth, maxTime);
            float right = timeX(plotLeft, plotWidth, center + halfWidth, maxTime);
            float bottom = rowAreaBottom + (entities.size() - rowIndex - 1) * rowHeight + 4f;
            float bandHeight = Math.max(1f, rowHeight - 8f);
            float alpha = resolving && Math.abs(manager.getTime() - center) <= halfWidth ? 1f : 0.62f;

            drawRect(batch, left, bottom, Math.max(1f, right - left), bandHeight,
                windowColor, parentAlpha * alpha);

            float perfectLeft = timeX(plotLeft, plotWidth, center - perfectHalfWidth, maxTime);
            float perfectRight = timeX(plotLeft, plotWidth, center + perfectHalfWidth, maxTime);
            drawRect(batch, perfectLeft, bottom, Math.max(1f, perfectRight - perfectLeft), bandHeight,
                perfectWindowColor, parentAlpha * alpha);
        }
    }

    private void drawActionBars(Batch batch, float plotLeft, float plotWidth, float maxTime,
                                float rowAreaBottom, float rowHeight, float parentAlpha) {
        for (ActionIntent intent : intents) {
            int actorIndex = entities.indexOf(intent.getActor());
            if (actorIndex < 0) continue;

            float startX = timeX(plotLeft, plotWidth, intent.getStartTime(), maxTime);
            float endX = timeX(plotLeft, plotWidth, intent.getEndTime(), maxTime);
            float impactX = timeX(plotLeft, plotWidth,
                intent.getEndTime() + manager.getConfig().windowHalfWidth(), maxTime);
            float rowBottom = rowAreaBottom + (entities.size() - actorIndex - 1) * rowHeight;
            float barY = rowBottom + rowHeight * 0.38f;
            float barHeight = Math.max(7f, rowHeight * 0.28f);
            Color actionColor = actionColor(intent);
            Color outcomeColor = intent.isCancelled() ? warningColor
                : intent.isResolved() ? successColor : actionColor;

            drawRect(batch, startX, barY, Math.max(2f, endX - startX), barHeight,
                actionColor, parentAlpha * (intent.isResolved() ? 0.4f : 0.94f));
            drawRect(batch, impactX - 1.5f, rowBottom + 4f, 3f, rowHeight - 8f,
                outcomeColor, parentAlpha);

            if (intent.isCancelled()) {
                drawText(batch, "X", Math.min(impactX + 3f, getWidth() - 14f),
                    rowBottom + rowHeight - 4f, warningColor, parentAlpha);
            }

            float availableWidth = endX - startX - 12f;
            layout.setText(font, intent.getAction().label());
            if (availableWidth > layout.width) {
                float labelBaseline = rowBottom + (rowHeight + font.getLineHeight()) * 0.5f - 2f;
                drawText(batch, intent.getAction().label(), startX + 6f, labelBaseline,
                    Color.WHITE, parentAlpha);
            }

            if (intent.hasBonus()) {
                String mark = bonusMark(intent.getBonus());
                Color markColor = switch (intent.getBonus()) {
                    case PERFECT -> successColor;
                    case GOOD -> activeColor;
                    case MISS -> warningColor;
                    case NONE -> mutedColor;
                };
                float markX = Math.min(impactX + 3f, getWidth() - 14f);
                drawText(batch, mark, markX, rowBottom + rowHeight - 4f, markColor, parentAlpha);
            }
        }
    }

    private void drawCurrentTime(Batch batch, float plotLeft, float plotWidth, float maxTime,
                                 float rowAreaBottom, float rowAreaTop, float parentAlpha) {
        if (manager.getState() == BattleManager.State.PLANNING) return;
        float x = timeX(plotLeft, plotWidth, manager.getTime(), maxTime);
        drawRect(batch, x - 1f, rowAreaBottom, 2f, rowAreaTop - rowAreaBottom,
            cursorColor, parentAlpha);
    }

    private void drawRowLabels(Batch batch, float rowAreaTop, float rowHeight, float parentAlpha) {
        for (int index = 0; index < entities.size(); index++) {
            BattleEntity entity = entities.get(index);
            float bottom = rowAreaTop - (index + 1) * rowHeight;
            float baseline = bottom + (rowHeight + font.getLineHeight()) * 0.5f - 2f;
            Color teamColor = entity.isPlayerControlled() ? partyColor : enemyColor;
            drawRect(batch, 7f, bottom + 7f, 4f, Math.max(6f, rowHeight - 14f), teamColor, parentAlpha);

            String name = (entity.isPlayerControlled() ? "P " : "E ") + entity.getName()
                + "  " + entity.getCurrentHp() + "/" + entity.getMaxHp();
            Color textColor = entity.isAlive() ? Color.WHITE : disabledColor;
            drawText(batch, name, 20f, baseline, textColor, parentAlpha);

            if (entity == selectedActor && manager.getState() == BattleManager.State.PLANNING) {
                drawText(batch, ">", LEFT_GUTTER - 13f, baseline, activeColor, parentAlpha);
            }
        }
    }

    private Color actionColor(ActionIntent intent) {
        if (intent.getAction().targetType() == TargetType.ALLY
            || intent.getAction().targetType() == TargetType.SELF) {
            return healColor;
        }
        return intent.getActor().isPlayerControlled() ? partyColor : enemyColor;
    }

    private float rowCenter(float rowAreaBottom, float rowHeight, int rowIndex) {
        return rowAreaBottom + (entities.size() - rowIndex - 0.5f) * rowHeight;
    }

    private float timeX(float plotLeft, float plotWidth, float time, float maxTime) {
        float fraction = Math.max(0f, Math.min(1f, time / maxTime));
        return plotLeft + fraction * plotWidth;
    }

    private String bonusMark(BonusTier bonus) {
        return switch (bonus) {
            case PERFECT -> "P";
            case GOOD -> "G";
            case MISS -> "M";
            case NONE -> "AI";
        };
    }

    private String formatTime(float time) {
        return String.format(Locale.ROOT, "%.2fs", time);
    }

    private void drawRect(Batch batch, float x, float y, float width, float height,
                          Color color, float parentAlpha) {
        if (width <= 0f || height <= 0f) return;
        batchColor.set(batch.getColor());
        batch.setColor(color.r, color.g, color.b, color.a * parentAlpha);
        pixel.draw(batch, x, y, width, height);
        batch.setColor(batchColor);
    }

    private void drawText(Batch batch, String text, float x, float y, Color color, float parentAlpha) {
        fontColor.set(font.getColor());
        font.setColor(color.r, color.g, color.b, color.a * parentAlpha);
        font.draw(batch, text, x, y);
        font.setColor(fontColor);
    }
}
