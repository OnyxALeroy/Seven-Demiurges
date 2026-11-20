# Architecture technique du système de combat à notches

Ce document complète [`turn-based-system.md`](turn-based-system.md). Le premier décrit les **règles de jeu** ; celui-ci décrit **comment c'est implémenté**, où sont les responsabilités et pourquoi certains choix ont été faits.

## 1. Principes directeurs

- **Simulation et présentation sont séparées.** Le package `battle/` n'instancie ni `Stage`, ni `SpriteBatch`, ni `Skin`. Il avance via `update(float delta)` et émet des événements. `screen/` et `battle/ui/` font le rendu et transmettent les entrées.
- **Le temps est simulé, pas attendu.** Il n'y a ni `Thread`, ni `Timer`, ni `sleep` : le temps du combat est un accumulateur alimenté par le `delta` du rendu libGDX.
- **Aucun hasard.** Pas de RNG, pas de `Math.random()`, pas d'IA aléatoire. Deux exécutions avec les mêmes plans et les mêmes appuis produisent exactement le même résultat.
- **Les données vivantes sont peu nombreuses et explicites.** Les valeurs de configuration et les messages sont des `record` ; seul l'état en cours de résolution est mutable.

## 2. Carte des fichiers

Simulation, dans `core/src/main/java/com/onyxleroy/sevendemiurges/battle/` :

- `BattleConfig.java` — paramètres du tour, `record` validé.
- `NotchClock.java` — horloge à accumulateur, convertit les secondes en notches.
- `BattleInput.java` — mapping touches/entités et file d'appuis horodatés.
- `TurnPlan.java` — file d'actions d'une entité, avec contrôle du budget.
- `ActionIntent.java` — action datée et son état d'exécution.
- `BattleAction.java` et `SimpleBattleAction.java` — contrat d'action et implémentation dégâts/soin.
- `BonusTier.java`, `TargetType.java` — paliers de timing et types de cible.
- `BattleEntity.java`, `Combatant.java` — entité abstraite et combattant concret.
- `BattleEvent.java` — messages émis vers la présentation.
- `AIController.java` — construction des plans ennemis.
- `BattleManager.java` — machine à états et moteur de résolution.
- `BattleActions.java`, `BattleFactory.java` — actions et bataille de démonstration.

Données et présentation :

- `data/BattleData.java` — les deux équipes et leurs requêtes.
- `screen/BattleScreen.java` — écran libGDX, pont entre input, simulation et scène.
- `screen/FirstScreen.java` — déclencheur du combat (`B`).
- `battle/ui/BattleHud.java` — planification, timeline, fenêtres et journal.
- `battle/ui/BattleSkin.java` — skin Scene2D construit en code.

Tests, dans `core/src/test/java/com/onyxleroy/sevendemiurges/battle/` : `NotchClockTest`, `TurnPlanTest`, `BattleInputTest`, `AIControllerTest`, `BattleManagerTest`.

## 3. Modèle de données

### Configuration

`BattleConfig.java:4` est un `record` :

```java
public record BattleConfig(int notchesPerTurn, float notchDuration,
                           float inputWindow, float perfectRatio) {
```

Le constructeur compact (`:5`) refuse les valeurs incohérentes : budget nul, durée de notch nulle, fenêtre qui ne tient pas dans une notch, ratio hors de `0..1`. Les dérivées sont calculées à la volée : `windowHalfWidth()` (`:20`), `notchTime(n) = n × notchDuration` (`:28`) et `turnDuration() = notchesPerTurn × notchDuration + windowHalfWidth()` (`:24`). Le manager accepte une config injectée, ce qui permet aux tests de réduire la durée d'un tour à quelques dixièmes de seconde.

### Entités

`BattleEntity.java:5` porte `id`, `name`, `currentHp`, `maxHp`, `speed` et `playerControlled`. `speed` est volontairement conservé mais n'est lu nulle part : l'ordre vient du coût des actions. `takeDamage()` et `heal()` bornent les PV entre `0` et `maxHp`. `Combatant.java:4` est une sous-classe concrète sans comportement : les décisions viennent du joueur via le HUD ou de `AIController`.

`BattleData.java:11` expose des vues non modifiables de `party` et `enemies`, et un `getAll()` qui renvoie une nouvelle liste dans l'ordre **partie puis ennemis**. Cet ordre est déterministe et sert de clé de départage lors de la résolution. `getOpposingTeam()` (`:37`) utilise `List.contains`, donc l'identité de l'objet puisque `BattleEntity` ne redéfinit pas `equals`.

### Plans et intents

`TurnPlan.java:9` stocke des `Request(action, target)` immuables et un compteur `usedNotches`. `add()` (`:43`) refuse une action dont le coût dépasse le budget restant. La conversion en timeline est pure :

```
cursor = 1
pour chaque requête :
    start = cursor
    end   = cursor + action.notchCost() - 1
    cursor = end + 1
```

`buildIntents()` (`:51`) produit des `ActionIntent` avec ces bornes. Les actions d'un même acteur ne se chevauchent jamais, mais les acteurs partagent la même timeline, donc plusieurs actions peuvent résoudre sur la même notch.

`ActionIntent.java:6` est mutable par nécessité : `setTarget()` gère le retarget, `setBonus()` enregistre le timing, `markResolved()` garantit qu'une action ne résout qu'une fois. C'est le seul objet dont l'état change pendant la simulation.

### Actions et bonus

`BattleAction.java:4` définit quatre méthodes : `label()`, `notchCost()`, `targetType()` et `resolve(user, target, bonus)`. `SimpleBattleAction.java:39` calcule `round(power × bonus.multiplier())` et appelle `takeDamage()` ou `heal()` selon son flag.

`BonusTier.java` distingue `MISS` et `NONE`. Les deux ont un multiplicateur de `1.0`, mais leur sémantique diffère : `MISS` signifie « joueur sans appui valide », `NONE` signifie « action de l'IA, aucun input n'est prévu ». `PERFECT` vaut `1.5` et `GOOD` vaut `1.2`.

### Événements et entrées

`BattleEvent.java:4` est un `record` à huit champs dont la plupart sont `null` selon le type. Des factories statiques (`turnStarted`, `notchStarted`, `windowOpened`, `actionResolved`, `entityDied`…) évitent aux appelateurs de construire ces objets à la main. Les champs non utilisés restent `null` : c'est un choix de simplicité, pas un modèle d'événements typé par sous-classes.

`BattleInput.java:13` définit `Press(keyCode, entity, time)`. `bind()` associe un code de touche à une entité, `press()` ajoute un appui horodaté dans une `ArrayDeque`, `drain()` vide la file. Le timestamp est fourni par l'appelant : la simulation ne lit jamais `Gdx.input` directement.

## 4. Machine à états

```mermaid
stateDiagram-v2
    [*] --> PLANNING: startBattle() / beginTurn()
    PLANNING --> RESOLVING: submitPlans(plans)
    RESOLVING --> BATTLE_END: checkBattleEnd()
    RESOLVING --> PLANNING: notch 7 écoulée / beginTurn()
    BATTLE_END --> [*]
```

Les états sont déclarés dans `BattleManager.java:19`. `startBattle()` (`:50`) exige `turn == 0` puis appelle `beginTurn()` (`:55`), qui incrémente le tour, vide les intents et l'horloge, et émet `TURN_STARTED`.

`submitPlans()` (`:66`) est le seul passage vers `RESOLVING`. Il vérifie :

- qu'un plan existe pour chaque entité vivante ;
- que son propriétaire est la bonne entité ;
- que son budget ne dépasse pas `notchesPerTurn` ;
- que chaque cible est vivante et compatible avec `TargetType` (`:90`).

Toute erreur lève `IllegalArgumentException` et laisse le manager en `PLANNING`. `update()` ne fait rien tant que l'état n'est pas `RESOLVING`.

## 5. Boucle de simulation

`BattleManager.update()` (`:108`) borne le `delta` à 0,25 s pour éviter qu'une longue pause ne déclenche des centaines de pas d'un coup, puis découpe en sous-pas de 1/120 s :

```java
float remaining = Math.min(Math.max(delta, 0f), MAX_FRAME_DELTA);
while (remaining > 0f && state == State.RESOLVING) {
    float step = Math.min(remaining, SIM_STEP);
    advance(step);
    remaining -= step;
}
```

Le sous-pas est la réponse au problème du framerate : une fenêtre de 240 ms traversée en un seul `delta` de 16 ms pourrait être manquée si on ne testait qu'aux frontières de frames. À 120 Hz simulé, les transitions « fenêtre ouverte » et « action résolue » sont toujours échantillonnées dans l'ordre.

`advance()` (`:118`) enchaîne cinq étapes :

```mermaid
flowchart TD
    A[clock.advance pas] --> B[émettre NOTCH_STARTED]
    B --> C[drain des appuis]
    C --> D[attribuer les bonus]
    D --> E[updateWindows transitions]
    E --> F[resolveDue effets]
    F --> G{partie terminée ?}
    G -- oui --> H[VICTOIRE ou DEFAITE]
    G -- non --> I{tour écoulé ?}
    I -- oui --> J[TURN_ENDED puis beginTurn]
    I -- non --> K[attendre le prochain update]
```

### Horloge

`NotchClock.java:26` calcule le notch courant avec `min(7, floor(time / notchDuration) + 1)`. `advance()` (`:36`) retourne la liste des notches nouvellement franchies ; si un pas en traverse plusieurs, elles sont toutes émises dans l'ordre. `isFinished()` (`:31`) compare `time` à `turnDuration()`, qui inclut la queue de fin de la dernière fenêtre.

### Attribution des bonus

`findOpenIntent()` (`:143`) cherche un intent non résolu dont l'acteur correspond à l'appui et dont l'instant de résolution vérifie `|press.time() - notchTime(endNotch)| <= windowHalfWidth`. `tierFor()` (`:154`) retourne `PERFECT` si l'écart est inférieur à `windowHalfWidth × perfectRatio`, sinon `GOOD`. Le premier appui valide gagne grâce au test `!intent.hasBonus()` ; les autres touches sont ignorées par `BattleInput.press()` si elles ne sont pas bindées.

### Résolution

`resolveDue()` (`:181`) parcourt les intents dans l'ordre de leur insertion, c'est-à-dire l'ordre des plans des entités, lui-même déterminé par `BattleData.getAll()`. En cas de résolution simultanée, cet ordre fait office de départage.

Trois cas sont gérés avant d'appliquer l'effet :

- acteur mort → l'action est marquée résolue sans effet ;
- cible morte → `findReplacement()` (`:222`) cherche le premier vivant du même camp pour une action `ALLY` ou `ENEMY`, ou l'acteur lui-même pour `SELF` ; s'il n'y en a pas, l'action est annulée ;
- sinon, le bonus est choisi : `intent.getBonus()` ou `MISS` pour un joueur, `NONE` pour l'IA.

Après `resolve()`, le manager émet `ACTION_RESOLVED`, puis `ENTITY_DIED` si la cible est tombée, puis `BATTLE_ENDED` si `checkBattleEnd()` (`:240`) détecte une équipe éteinte. L'ordre de vérification donne la priorité à la défaite si les deux équipes tombent sur la même notch.

## 6. Événements et présentation

Les événements sont empilés dans une `ArrayDeque` et récupérés par `drainEvents()` (`:294`). Cette file est le seul canal du moteur vers l'interface : aucun appel direct du manager vers le HUD.

```mermaid
sequenceDiagram
    participant E as BattleScreen
    participant M as BattleManager
    participant H as BattleHud
    participant I as BattleInput
    E->>M: update(delta)
    M->>M: sous-pas, horloge, résolution
    M-->>H: drainEvents()
    E->>H: refresh()
    H->>H: met à jour labels et timeline
    E->>H: keyDown(code) via InputProcessor
    alt phase RESOLVING
        H->>I: press(code, manager.getTime())
    else phase PLANNING
        H->>H: 1/2/3, fleches, Entree, Espace
        H->>M: submitPlans(plans joueurs + plans IA)
    end
```

`BattleScreen.java:25` crée le skin, le manager, la bataille de démonstration et le `Stage`. `bindTimingKeys()` (`:37`) associe J, K, L et `;` aux membres du groupe dans leur ordre dans `BattleData`. `render()` (`:46`) applique strictement l'ordre `update → refresh → act → draw`, donc le HUD affiche toujours l'état après simulation. `BattleScreen` implémente `InputProcessor` et délègue `keyDown` au HUD (`:85`).

`BattleHud.java:84` commence par vider la file d'événements, puis détecte un changement de tour pour reconstruire ses plans (`beginPlanning`, `:124`). En phase de planification, `handleKeyDown()` (`:99`) traite les touches de choix ; `finishHero()` (`:148`) ajoute les plans IA via `AIController` et soumet l'ensemble. En phase de résolution, toute touche est transmise à `BattleInput` avec le temps courant. Les couples `INPUT_WINDOW_OPENED` et `INPUT_WINDOW_CLOSED` pilotent la surbrillance des lignes, et `ACTION_RESOLVED` alimente le journal.

`BattleSkin.java:17` construit un `Skin` en code avec un `BitmapFont` par défaut et un drawable 1×1 teinté. Ce choix évite de charger `ui/uiskin.json`, dont les fichiers `.fnt` référencent un `font.png` absent du dépôt.

`FirstScreen.java:55` teste `isKeyJustPressed(B)`, remplace l'écran courant et libère ses ressources. L'initialisation de la caméra y a aussi été corrigée : elle était déclarée mais jamais instanciée.

## 7. Vérification

La configuration Gradle a été corrigée : `core/build.gradle:21` applique `useJUnitPlatform()` à la tâche `test` standard, et `battleTest` n'est plus qu'un alias. Les commandes de référence sont :

```bash
./gradlew :core:test
./gradlew build
./gradlew lwjgl3:run
```

Les tests sont headless : ils injectent une `BattleConfig` courte et appellent `manager.update()` en boucle (`BattleManagerTest.java:16`). Ils couvrent l'horloge et les rattrapages de frame, le budget et les bornes des intents, l'ordre de résolution, le retarget, l'annulation sur mort de l'acteur, les trois paliers de timing, les appuis hors fenêtre, les plans manquants ou invalides, et l'absence de bonus côté IA.

## 8. Limites connues et évolutions possibles

- Les événements ne pilotent pour l'instant que du texte : aucune animation, aucun son, aucune visualisation de l'impact. Leur file n'est pas poolée.
- `BattleHud.rebuildRows()` (`:265`) recrée les labels à chaque frame. C'est simple et suffisant pour six combattants, mais ce serait le premier point à optimiser pour une vraie interface.
- Le HUD propose trois actions codées en dur dans `BattleActions` ; le moteur, lui, accepte n'importe quelle implémentation de `BattleAction`.
- Les intents sont parcourus linéairement à chaque sous-pas. Le coût reste trivial à cette échelle, mais une file indexée par notch serait plus directe.
- Le nombre de notches, la durée d'une notch et la fenêtre sont globaux au `BattleManager`. Un paramétrage par combat, par personnage ou par action demanderait de déplacer ces valeurs dans `BattleAction`.
- Pas de gamepad, pas de sauvegarde de bataille, pas d'annulation de plan, pas de tap tempo : la fenêtre unique à trois paliers est volontairement le minimum jouable.
