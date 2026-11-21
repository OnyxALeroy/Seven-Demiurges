package com.onyxleroy.sevendemiurges.battle.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.onyxleroy.sevendemiurges.battle.ActionIntent;
import com.onyxleroy.sevendemiurges.battle.AIController;
import com.onyxleroy.sevendemiurges.battle.BattleAction;
import com.onyxleroy.sevendemiurges.battle.BattleActions;
import com.onyxleroy.sevendemiurges.battle.BattleEntity;
import com.onyxleroy.sevendemiurges.battle.BattleEvent;
import com.onyxleroy.sevendemiurges.battle.BattleManager;
import com.onyxleroy.sevendemiurges.battle.TurnPlan;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** HUD de combat : planification, timeline de notches et fenêtres d'input. */
public final class BattleHud extends Table {
    public static final int[] TIMING_KEYS = {
        Input.Keys.J, Input.Keys.K, Input.Keys.L, Input.Keys.SEMICOLON
    };

    private static final List<BattleAction> ACTIONS = List.of(
        BattleActions.QUICK_STRIKE,
        BattleActions.HEAVY_STRIKE,
        BattleActions.HEAL
    );
    private static final int MAX_LOG_LINES = 7;

    private final Skin skin;
    private final BattleManager manager;
    private final AIController ai = new AIController();

    private final Label title;
    private final Label timeline;
    private final Table partyRows;
    private final Table enemyRows;
    private final Label instructions;
    private final Label log;
    private final Deque<String> logLines = new ArrayDeque<>();

    private List<BattleEntity> heroes = List.of();
    private final Map<BattleEntity, TurnPlan> plans = new LinkedHashMap<>();
    private final Set<BattleEntity> openWindows = new HashSet<>();
    private int planningTurn = -1;
    private int planningIndex;
    private int actionIndex;
    private int targetIndex;

    public BattleHud(Skin skin, BattleManager manager) {
        this.skin = skin;
        this.manager = manager;
        this.title = new Label("", skin);
        this.timeline = new Label("", skin);
        this.partyRows = new Table(skin);
        this.enemyRows = new Table(skin);
        this.instructions = new Label("", skin);
        this.log = new Label("", skin);
        setFillParent(true);
        setBackground(skin.getDrawable("panel"));
        pad(18f);
        defaults().left().padBottom(6f);

        title.setColor(skin.getColor("highlightColor"));
        instructions.setColor(skin.getColor("white"));
        log.setColor(skin.getColor("disabledColor"));

        add(title).row();
        add(timeline).row();
        add(partyRows).row();
        add(enemyRows).row();
        add(instructions).row();
        add(log).expandY().top().row();
    }

    public void refresh() {
        for (BattleEvent event : manager.drainEvents()) {
            handleEvent(event);
        }
        if (manager.getState() == BattleManager.State.PLANNING && manager.getTurn() != planningTurn) {
            beginPlanning();
        }

        title.setText("Tour " + manager.getTurn() + " - " + stateLabel());
        timeline.setText(buildTimeline());
        instructions.setText(buildInstructions());
        log.setText(String.join("\n", logLines));
        rebuildRows();
    }

    public boolean handleKeyDown(int keyCode) {
        if (manager.getState() == BattleManager.State.RESOLVING) {
            manager.getInput().press(keyCode, manager.getTime());
            return true;
        }
        if (manager.getState() != BattleManager.State.PLANNING || heroes.isEmpty()) {
            return false;
        }
        switch (keyCode) {
            case Input.Keys.NUM_1 -> actionIndex = 0;
            case Input.Keys.NUM_2 -> actionIndex = 1;
            case Input.Keys.NUM_3 -> actionIndex = 2;
            case Input.Keys.TAB, Input.Keys.RIGHT -> targetIndex++;
            case Input.Keys.LEFT -> targetIndex--;
            case Input.Keys.ENTER -> addSelectedAction();
            case Input.Keys.SPACE -> finishHero();
            case Input.Keys.BACKSPACE -> plans.put(heroes.get(planningIndex), new TurnPlan(heroes.get(planningIndex)));
            default -> {
                return false;
            }
        }
        clampTarget();
        return true;
    }

    private void beginPlanning() {
        planningTurn = manager.getTurn();
        heroes = manager.getData().getParty().stream().filter(BattleEntity::isAlive).toList();
        plans.clear();
        for (BattleEntity hero : heroes) {
            plans.put(hero, new TurnPlan(hero));
        }
        planningIndex = 0;
        actionIndex = 0;
        targetIndex = 0;
        openWindows.clear();
    }

    private void addSelectedAction() {
        BattleEntity hero = heroes.get(planningIndex);
        List<BattleEntity> targets = currentTargets(hero);
        if (targets.isEmpty()) return;
        BattleEntity target = targets.get(Math.floorMod(targetIndex, targets.size()));
        TurnPlan plan = plans.get(hero);
        if (!plan.add(currentAction(), target, manager.budgetOf(hero))) {
            pushLog("Budget insuffisant pour " + currentAction().label());
        }
    }

    private void finishHero() {
        if (planningIndex < heroes.size() - 1) {
            planningIndex++;
            actionIndex = 0;
            targetIndex = 0;
            return;
        }
        Map<BattleEntity, TurnPlan> all = new LinkedHashMap<>(plans);
        all.putAll(ai.buildPlans(manager.getData(), manager.getConfig()));
        manager.submitPlans(all);
        pushLog("Resolution du tour " + manager.getTurn());
    }

    private void clampTarget() {
        if (heroes.isEmpty()) return;
        int size = currentTargets(heroes.get(planningIndex)).size();
        targetIndex = size == 0 ? 0 : Math.floorMod(targetIndex, size);
    }

    private BattleAction currentAction() {
        return ACTIONS.get(actionIndex);
    }

    private List<BattleEntity> currentTargets(BattleEntity hero) {
        return switch (currentAction().targetType()) {
            case ENEMY -> manager.getData().getEnemies().stream().filter(BattleEntity::isAlive).toList();
            case ALLY -> manager.getData().getParty().stream().filter(BattleEntity::isAlive).toList();
            case SELF -> List.of(hero);
        };
    }

    private void handleEvent(BattleEvent event) {
        switch (event.type()) {
            case INPUT_WINDOW_OPENED -> openWindows.add(event.actor());
            case INPUT_WINDOW_CLOSED -> openWindows.remove(event.actor());
            case ACTION_RESOLVED -> pushLog(event.actor().getName() + " : " + event.action().label()
                + " -> " + event.target().getName() + " [" + event.bonus() + "]");
            case ENTITY_DIED -> pushLog(event.actor().getName() + " est K.O.");
            case TURN_ENDED -> openWindows.clear();
            case BATTLE_ENDED -> pushLog(event.text().equals("VICTORY") ? "Victoire !" : "Defaite...");
            default -> {
            }
        }
    }

    private void pushLog(String line) {
        logLines.addLast(line);
        while (logLines.size() > MAX_LOG_LINES) {
            logLines.removeFirst();
        }
    }

    private String stateLabel() {
        return switch (manager.getState()) {
            case PLANNING -> "planification";
            case RESOLVING -> "resolution";
            case VICTORY -> "victoire";
            case DEFEAT -> "defaite";
            case TURN_END -> "fin de tour";
        };
    }

    private String buildTimeline() {
        int current = manager.getState() == BattleManager.State.RESOLVING ? manager.getCurrentNotch() : 0;
        StringBuilder builder = new StringBuilder("Repères : ");
        for (int notch = 1; notch <= manager.getConfig().notchesPerTurn(); notch++) {
            builder.append(notch == current ? "[>" + notch + "<]" : "[ " + notch + " ]").append(' ');
        }
        return builder.toString();
    }

    private String buildInstructions() {
        if (manager.getState() == BattleManager.State.VICTORY) {
            return "Combat termine : victoire. Ferme la fenetre pour quitter.";
        }
        if (manager.getState() == BattleManager.State.DEFEAT) {
            return "Combat termine : defaite. Ferme la fenetre pour quitter.";
        }
        if (manager.getState() == BattleManager.State.RESOLVING) {
            String keys = String.join(" ", keyLabels());
            return "Resolution - appuie sur " + keys + " au bon moment pour booster.\n"
                + "Fenetres ouvertes : " + openWindowNames();
        }
        BattleEntity hero = heroes.get(planningIndex);
        List<BattleEntity> targets = currentTargets(hero);
        String targetName = targets.isEmpty() ? "-" : targets.get(Math.floorMod(targetIndex, targets.size())).getName();
        TurnPlan plan = plans.get(hero);
        return "Planification de " + hero.getName() + " - 1/2/3 action | <-/-> cible | Entree ajouter | Espace valider | Retour arriere effacer\n"
            + "Action : " + currentAction().label() + " (" + currentAction().notchCost() + " notches)"
            + " | Cible : " + targetName
            + " | Budget : " + plan.getUsedNotches() + "/" + manager.budgetOf(hero);
    }

    private String openWindowNames() {
        if (openWindows.isEmpty()) return "aucune";
        List<String> names = new ArrayList<>();
        for (BattleEntity entity : openWindows) {
            names.add(entity.getName());
        }
        return String.join(", ", names);
    }

    private List<String> keyLabels() {
        List<String> labels = new ArrayList<>();
        for (BattleEntity hero : heroes) {
            if (hero.isAlive()) {
                labels.add(Input.Keys.toString(TIMING_KEYS[keyIndex(hero)]));
            }
        }
        return labels;
    }

    private int keyIndex(BattleEntity hero) {
        int index = manager.getData().getParty().indexOf(hero);
        return Math.max(0, Math.min(index, TIMING_KEYS.length - 1));
    }

    private void rebuildRows() {
        partyRows.clearChildren();
        for (BattleEntity hero : heroes) {
            String key = Input.Keys.toString(TIMING_KEYS[keyIndex(hero)]);
            String description = manager.getState() == BattleManager.State.PLANNING
                ? describePlan(plans.get(hero))
                : describeIntents(hero);
            Label label = new Label("[" + key + "] " + hero.getName() + "  PV "
                + hero.getCurrentHp() + "/" + hero.getMaxHp() + "  " + description, skin);
            if (openWindows.contains(hero)) label.setColor(skin.getColor("highlightColor"));
            if (!hero.isAlive()) label.setColor(skin.getColor("disabledColor"));
            partyRows.add(label).left().row();
        }

        enemyRows.clearChildren();
        for (BattleEntity enemy : manager.getData().getEnemies()) {
            String description = manager.getState() == BattleManager.State.RESOLVING
                ? describeIntents(enemy)
                : "";
            Label label = new Label(enemy.getName() + "  PV " + enemy.getCurrentHp() + "/" + enemy.getMaxHp()
                + "  " + description, skin);
            if (!enemy.isAlive()) label.setColor(skin.getColor("disabledColor"));
            enemyRows.add(label).left().row();
        }
    }

    private String describePlan(TurnPlan plan) {
        if (plan == null || plan.getRequests().isEmpty()) return "attend";
        StringBuilder builder = new StringBuilder();
        int speed = plan.getOwner().getSpeed();
        int cumulative = 0;
        for (TurnPlan.Request request : plan.getRequests()) {
            int next = cumulative + request.action().notchCost();
            if (builder.length() > 0) builder.append(" | ");
            builder.append(request.action().label()).append(" -> ").append(request.target().getName())
                .append(" (").append(seconds(manager.getConfig().endTime(cumulative, speed)))
                .append("->").append(seconds(manager.getConfig().endTime(next, speed))).append(')');
            cumulative = next;
        }
        return builder.toString();
    }

    private String describeIntents(BattleEntity actor) {
        StringBuilder builder = new StringBuilder();
        for (ActionIntent intent : manager.getIntents()) {
            if (intent.getActor() != actor) continue;
            if (builder.length() > 0) builder.append(" | ");
            builder.append(intent.getAction().label()).append(" -> ").append(intent.getTarget().getName())
                .append(" (").append(seconds(intent.getStartTime()))
                .append("->").append(seconds(intent.getEndTime())).append(')');
            if (intent.isResolved()) builder.append(" [fait]");
        }
        return builder.toString();
    }

    private String seconds(float value) {
        return String.format(Locale.ROOT, "%.2fs", value);
    }
}
