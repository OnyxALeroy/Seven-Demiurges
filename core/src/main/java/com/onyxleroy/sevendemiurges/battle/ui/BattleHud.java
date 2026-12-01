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
import com.onyxleroy.sevendemiurges.battle.TargetType;
import com.onyxleroy.sevendemiurges.battle.TurnPlan;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Interface clavier de combat et état de présentation du HUD. */
public final class BattleHud extends Table {
    public static final int[] TIMING_KEYS = {
        Input.Keys.J, Input.Keys.K, Input.Keys.L, Input.Keys.SEMICOLON
    };

    private static final List<BattleAction> ACTIONS = List.of(
        BattleActions.QUICK_STRIKE,
        BattleActions.HEAVY_STRIKE,
        BattleActions.HEAL
    );
    private static final int MAX_LOG_LINES = 4;

    private final BattleManager manager;
    private final AIController ai = new AIController();
    private final Label title;
    private final BattleTimeline timeline;
    private final Label status;
    private final Label controls;
    private final Label logHeading;
    private final Label log;
    private final Deque<String> logLines = new ArrayDeque<>();
    private final Set<BattleEntity> openWindows = new LinkedHashSet<>();

    private List<BattleEntity> heroes = List.of();
    private List<ActionIntent> planningPreview = List.of();
    private final Map<BattleEntity, TurnPlan> plans = new LinkedHashMap<>();
    private int planningTurn = -1;
    private int planningIndex;
    private int actionIndex;
    private int targetIndex;

    public BattleHud(Skin skin, BattleManager manager) {
        this.manager = manager;
        this.title = new Label("", skin);
        this.timeline = new BattleTimeline(manager, skin);
        this.status = new Label("", skin);
        this.controls = new Label("", skin);
        this.logHeading = new Label("JOURNAL DU COMBAT", skin);
        this.log = new Label("", skin);

        setFillParent(true);
        setBackground(skin.getDrawable("panel"));
        pad(18f, 24f, 18f, 24f);
        defaults().left();

        title.setColor(skin.getColor("highlightColor"));
        status.setColor(skin.getColor("white"));
        status.setWrap(true);
        controls.setColor(skin.getColor("disabledColor"));
        controls.setWrap(true);
        logHeading.setColor(skin.getColor("highlightColor"));
        log.setColor(skin.getColor("disabledColor"));
        log.setWrap(true);

        add(title).growX().padBottom(8f).row();
        add(timeline).growX().padBottom(14f).row();
        add(status).growX().padBottom(5f).row();
        add(controls).growX().padBottom(12f).row();
        add(logHeading).growX().padBottom(4f).row();
        add(log).growX().expandY().top();
    }

    public void refresh() {
        for (BattleEvent event : manager.drainEvents()) {
            handleEvent(event);
        }
        if (manager.getState() == BattleManager.State.PLANNING && manager.getTurn() != planningTurn) {
            beginPlanning();
        }

        title.setText("TOUR " + manager.getTurn() + "  |  " + stateLabel());
        timeline.setIntents(currentTimelineIntents(), selectedHero());
        status.setText(buildStatus());
        controls.setText(buildControls());
        log.setText(String.join("\n", logLines));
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
            case Input.Keys.BACKSPACE -> clearCurrentPlan();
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
        refreshPlanningPreview();
    }

    private void addSelectedAction() {
        BattleEntity hero = selectedHero();
        BattleAction action = currentAction();
        List<BattleEntity> targets = currentTargets(hero);
        if (targets.isEmpty()) {
            pushLog("Aucune cible valide pour " + action.label() + ".");
            return;
        }

        BattleEntity target = targets.get(Math.floorMod(targetIndex, targets.size()));
        TurnPlan plan = plans.get(hero);
        if (!plan.add(action, target, manager.budgetOf(hero))) {
            pushLog("Budget insuffisant : " + action.label() + " coute " + action.notchCost() + ".");
            return;
        }
        refreshPlanningPreview();
        pushLog(hero.getName() + " prepare " + action.label() + " -> " + target.getName() + ".");
    }

    private void clearCurrentPlan() {
        BattleEntity hero = selectedHero();
        plans.put(hero, new TurnPlan(hero));
        refreshPlanningPreview();
        pushLog("Plan de " + hero.getName() + " efface.");
    }

    private void finishHero() {
        if (planningIndex < heroes.size() - 1) {
            pushLog("Plan de " + selectedHero().getName() + " confirmé.");
            planningIndex++;
            actionIndex = 0;
            targetIndex = 0;
            return;
        }

        Map<BattleEntity, TurnPlan> allPlans = new LinkedHashMap<>(plans);
        allPlans.putAll(ai.buildPlans(manager.getData(), manager.getConfig()));
        manager.submitPlans(allPlans);
        pushLog("Resolution du tour " + manager.getTurn() + " lancee.");
    }

    private void refreshPlanningPreview() {
        List<ActionIntent> preview = new ArrayList<>();
        for (BattleEntity hero : heroes) {
            TurnPlan plan = plans.get(hero);
            if (plan != null) {
                preview.addAll(plan.buildIntents(manager.getConfig(), hero.getSpeed()));
            }
        }
        for (Map.Entry<BattleEntity, TurnPlan> entry : ai.buildPlans(manager.getData(), manager.getConfig()).entrySet()) {
            preview.addAll(entry.getValue().buildIntents(manager.getConfig(), entry.getKey().getSpeed()));
        }
        preview.sort(Comparator
            .comparingDouble((ActionIntent intent) -> intent.getEndTime())
            .thenComparing((left, right) -> Integer.compare(
                right.getActor().getSpeed(), left.getActor().getSpeed())));
        planningPreview = preview;
    }

    private List<ActionIntent> currentTimelineIntents() {
        return manager.getState() == BattleManager.State.PLANNING
            ? planningPreview
            : manager.getIntents();
    }

    private BattleEntity selectedHero() {
        return heroes.isEmpty() || planningIndex >= heroes.size() ? null : heroes.get(planningIndex);
    }

    private void clampTarget() {
        BattleEntity hero = selectedHero();
        if (hero == null) return;
        int size = currentTargets(hero).size();
        targetIndex = size == 0 ? 0 : Math.floorMod(targetIndex, size);
    }

    private BattleAction currentAction() {
        return ACTIONS.get(actionIndex);
    }

    private List<BattleEntity> currentTargets(BattleEntity hero) {
        if (hero == null) return List.of();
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
            case ACTION_CANCELLED -> pushLog(event.action().label() + " de " + event.actor().getName()
                + " annulee : " + event.text() + ".");
            case ENTITY_DIED -> pushLog(event.actor().getName() + " est K.O.");
            case TURN_ENDED -> openWindows.clear();
            case BATTLE_ENDED -> pushLog(event.text().equals("VICTORY") ? "Victoire !" : "Defaite.");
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
            case PLANNING -> "PLANIFICATION";
            case RESOLVING -> "RESOLUTION";
            case TURN_END -> "FIN DE TOUR";
            case VICTORY -> "VICTOIRE";
            case DEFEAT -> "DEFAITE";
        };
    }

    private String buildStatus() {
        if (manager.getState() == BattleManager.State.VICTORY
            || manager.getState() == BattleManager.State.DEFEAT) {
            return manager.getState() == BattleManager.State.VICTORY
                ? "Combat termine : victoire."
                : "Combat termine : defaite.";
        }
        if (manager.getState() == BattleManager.State.RESOLVING) {
            return "Temps : " + seconds(manager.getTime()) + " / " + seconds(manager.getConfig().turnDuration())
                + "   |   Fenetres actives : " + openWindowNames();
        }

        BattleEntity hero = selectedHero();
        if (hero == null) return "Aucun personnage disponible.";
        List<BattleEntity> targets = currentTargets(hero);
        String targetName = targets.isEmpty() ? "aucune" : targets.get(Math.floorMod(targetIndex, targets.size())).getName();
        TurnPlan plan = plans.get(hero);
        return "Personnage : " + hero.getName() + "   |   Action : " + currentAction().label() + " ("
            + currentAction().notchCost() + ")   |   Cible : " + targetName + "   |   Budget "
            + plan.getUsedNotches() + "/" + manager.budgetOf(hero)
            + "   |   Plan : " + plan.getRequests().size() + " action(s)";
    }

    private String buildControls() {
        if (manager.getState() == BattleManager.State.VICTORY
            || manager.getState() == BattleManager.State.DEFEAT) {
            return "R : recommencer le test     Echap : revenir a l'ecran precedent";
        }
        if (manager.getState() == BattleManager.State.RESOLVING) {
            return "Timing : " + String.join("  |  ", keyLabels())
                + "\nR : recommencer le test     Echap : revenir a l'ecran precedent";
        }
        return "1/2/3 : action     Fleches : cible     Entree : ajouter     Espace : valider"
            + "\nRetour arriere : effacer le plan actif     R : recommencer     Echap : retour";
    }

    private String openWindowNames() {
        if (openWindows.isEmpty()) return "aucune";
        List<String> names = new ArrayList<>();
        for (BattleEntity entity : openWindows) {
            names.add(entity.getName() + " [" + Input.Keys.toString(TIMING_KEYS[keyIndex(entity)]) + "]");
        }
        return String.join(", ", names);
    }

    private List<String> keyLabels() {
        List<String> labels = new ArrayList<>();
        for (BattleEntity hero : heroes) {
            if (hero.isAlive()) {
                labels.add(hero.getName() + "=" + Input.Keys.toString(TIMING_KEYS[keyIndex(hero)]));
            }
        }
        return labels;
    }

    private int keyIndex(BattleEntity hero) {
        int index = manager.getData().getParty().indexOf(hero);
        return Math.max(0, Math.min(index, TIMING_KEYS.length - 1));
    }

    private String seconds(float value) {
        return String.format(Locale.ROOT, "%.2fs", value);
    }
}
