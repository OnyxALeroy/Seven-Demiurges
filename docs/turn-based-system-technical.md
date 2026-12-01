# Guide technique du combat à notches

Ce document explique comment le moteur applique les [règles du combat](turn-based-system.md). Il s'adresse aux personnes qui modifient le code ; pour apprendre à jouer et comprendre le vocabulaire, commencer par le guide des règles.

## Le modèle en 5 étapes

1. `BattleHud` construit un `TurnPlan` pour chaque personnage joueur ; `AIController` prépare les plans ennemis.
2. `BattleManager.submitPlans()` vérifie les plans et les transforme en actions datées (`ActionIntent`).
3. Les actions partagent une timeline mesurée en secondes. `endTime` est l'instant de timing prévu (le centre de la fenêtre joueur), pas l'instant d'application de l'effet.
4. Une fenêtre joueur est ouverte autour de cet instant. Tous les effets deviennent dus à sa fermeture (`endTime + windowHalfWidth`) et sont appliqués au premier sous-pas de simulation qui suit, pour accepter les appuis tardifs et garder un ordre déterministe.
5. `BattleManager` émet des événements ; l'écran les transmet au HUD, qui met à jour textes et repères.

## 1. Principes directeurs

- **Simulation et présentation sont séparées.** Le package `battle/` n'instancie ni `Stage`, ni `SpriteBatch`, ni `Skin`. Il avance via `update(float delta)` et émet des événements. `screen/` et `battle/ui/` font le rendu et transmettent les entrées.
- **Le temps est simulé, pas attendu.** Il n'y a ni `Thread`, ni `Timer`, ni `sleep` : le temps du combat est un accumulateur alimenté par le `delta` du rendu libGDX.
- **La vitesse détermine budget et instants.** Il n'existe pas de compteur individuel qui s'incrémente à chaque frame : le budget est calculé au début du tour et les instants d'action sont dérivés du coût cumulé et de la vitesse.
- **Aucun hasard.** Pas de RNG, pas de `Math.random()`, pas d'IA aléatoire. Deux exécutions avec les mêmes plans et les mêmes appuis produisent exactement le même résultat.
- **Les valeurs et l'état sont séparés.** La configuration et les événements sont des `record` ; les PV, les plans et les intents portent l'état mutable du combat.

## 2. Carte des fichiers

Simulation, dans `core/src/main/java/com/onyxleroy/sevendemiurges/battle/` :

- `BattleConfig.java` — paramètres du tour, vitesse de référence et calculs de rythme/budget.
- `NotchClock.java` — métronome de référence et fin de tour.
- `BattleInput.java` — mapping touches/entités et file d'appuis horodatés.
- `TurnPlan.java` — file d'actions d'une entité et conversion en intents datés.
- `ActionIntent.java` — action avec instants continuels et état d'exécution.
- `BattleAction.java` et `SimpleBattleAction.java` — contrat d'action et implémentation dégâts/soin.
- `BonusTier.java`, `TargetType.java` — paliers de timing et types de cible.
- `BattleEntity.java`, `Combatant.java` — entité abstraite et combattant concret.
- `BattleEvent.java` — messages émis vers la présentation.
- `AIController.java` — construction des plans ennemis avec budget par vitesse.
- `BattleManager.java` — machine à états, tri des intents et moteur de résolution.
- `BattleActions.java`, `BattleFactory.java` — actions et bataille de démonstration.

Données et présentation :

- `data/BattleData.java` — les deux équipes et leurs requêtes.
- `screen/BattleScreen.java` — écran libGDX, pont entre input, simulation et scène.
- `screen/FirstScreen.java` — déclencheur du combat (`B`).
- `battle/ui/BattleHud.java` — planification, repères temporels, fenêtres et journal.
- `battle/ui/BattleSkin.java` — skin Scene2D construit en code.

Tests, dans `core/src/test/java/com/onyxleroy/sevendemiurges/battle/` : `NotchClockTest`, `TurnPlanTest`, `BattleInputTest`, `AIControllerTest`, `BattleManagerTest`.

## 3. Modèle de données

### Configuration

`BattleConfig` est un `record` à cinq composantes : `notchesPerTurn`, `notchDuration`, `inputWindow`, `perfectRatio` et `referenceSpeed`. Un constructeur à quatre arguments utilise `referenceSpeed = 8`. Les notches, la durée, la fenêtre, le ratio parfait et la vitesse de référence doivent respecter leurs bornes positives ; la fenêtre doit aussi être plus courte qu'une notch et `perfectRatio` doit être inférieur à 1.

Les dérivées sont calculées à la volée :

- `windowHalfWidth()` = `inputWindow / 2`.
- `turnDuration()` = `notchesPerTurn × notchDuration + windowHalfWidth()`.
- `notchRate(speed)` = `speed / (referenceSpeed × notchDuration)` notches par seconde.
- `budgetFor(speed)` = `floor(notchesPerTurn × speed / referenceSpeed)`.
- `endTime(cumulativeCost, speed)` = `cumulativeCost / notchRate(speed)` : centre de l'instant de timing.
- Échéance d'application de l'effet = `endTime + windowHalfWidth()`.

Avec les valeurs par défaut, `notchRate(speed) = speed / 4,8` et `budgetFor(speed) = floor(7 × speed / 8)`. Pour un coût 3, Cyr (vitesse 12) atteint son instant de timing à 1,20 s ; l'effet devient dû à 1,32 s et est appliqué au premier sous-pas suivant. Pour la Brute (vitesse 4), ces instants sont 3,60 s puis 3,72 s. Leur budget du tour est respectivement de 10 et 3 notches.

### Entités

`BattleEntity` porte `id`, `name`, `currentHp`, `maxHp`, `speed` et `playerControlled`. Le constructeur exige désormais `speed > 0` : une vitesse nulle rendrait le calcul de `endTime` impossible. `takeDamage()` et `heal()` bornent les PV entre `0` et `maxHp`. `Combatant` est une sous-classe concrète sans comportement : les décisions viennent du joueur via le HUD ou de `AIController`.

`BattleData` expose des vues non modifiables de `party` et `enemies`, et un `getAll()` qui renvoie une nouvelle liste dans l'ordre **partie puis ennemis**. Cet ordre est déterministe et sert de départage final lors de la résolution. `getOpposingTeam()` utilise `List.contains`, donc l'identité de l'objet puisque `BattleEntity` ne redéfinit pas `equals`.

### Plans et intents

`TurnPlan` stocke des `Request(action, target)` immuables et un compteur `usedNotches`. `add(action, target, maxNotches)` refuse une action dont le coût dépasse le budget passé par l'appelant. `buildIntents(config, speed)` convertit la file en intents datés :

```
cumul = 0
pour chaque requête :
    suivant = cumul + action.notchCost()
    start = endTime(cumul, speed)
    end   = endTime(suivant, speed) // centre de l'instant de timing
    cumul = suivant
```

Les intervalles d'actions d'un acteur s'enchaînent sans se chevaucher ; tous les acteurs partagent la même timeline. Pour les joueurs, `endTime` est le centre de la fenêtre de timing ; pour l'IA, c'est l'instant de timing prévu, sans fenêtre ni input. L'effet de toute action est appliqué à `endTime + windowHalfWidth`, ce qui conserve l'ordre prévu entre les actions simultanées. `ActionIntent` garde ses temps et son acteur/action fixes ; `setTarget()` permet le retarget, `setBonus()` enregistre le résultat de timing, et l'intent distingue action résolue et annulée. Les temps sont des secondes (`float`).

`AIController` construit les plans ennemis de façon déterministe : chaque ennemi vise le premier membre vivant du groupe, choisit `Frappe lourde` si son budget restant l'autorise, sinon `Coup rapide`, et répète jusqu'à épuiser son budget. Cette IA de démonstration n'utilise ni soin, ni input de timing.

### Actions et bonus

`BattleAction` définit quatre méthodes : `label()`, `notchCost()`, `targetType()` et `resolve(user, target, bonus)`. `SimpleBattleAction.resolve()` calcule `round(power × bonus.multiplier())` et appelle `takeDamage()` ou `heal()` selon son flag.

`BonusTier` distingue `MISS` et `NONE`. Les deux ont un multiplicateur de `1.0`, mais leur sémantique diffère : `MISS` signifie « joueur sans appui valide », `NONE` signifie « action de l'IA, aucun input n'est prévu ». `PERFECT` vaut `1.5` et `GOOD` vaut `1.2`.

### Événements et entrées

`BattleEvent` est un `record` à huit champs dont la plupart sont `null` selon le type. Des factories statiques (`turnStarted`, `notchStarted`, `windowOpened`, `actionResolved`, `actionCancelled`, `entityDied`…) évitent aux appelateurs de construire ces objets à la main. Les champs non utilisés restent `null` : c'est un choix de simplicité, pas un modèle d'événements typé par sous-classes.

`BattleInput` définit `Press(keyCode, entity, time)`. `bind()` associe un code de touche à une entité, `press()` ajoute un appui horodaté dans une `ArrayDeque`, `drain()` vide la file. Le timestamp est fourni par l'appelant : la simulation ne lit jamais `Gdx.input` directement. La fenêtre accepte un appui si `abs(press.time - endTime) <= windowHalfWidth`; le premier appui valide fixe le bonus.

## 4. Machine à états

```mermaid
stateDiagram-v2
    [*] --> PLANNING: startBattle() / beginTurn()
    PLANNING --> RESOLVING: submitPlans(plans)
    RESOLVING --> VICTORY: tous les ennemis sont K.-O.
    RESOLVING --> DEFEAT: tout le groupe est K.-O.
    RESOLVING --> PLANNING: durée du tour écoulée / beginTurn()
    VICTORY --> [*]
    DEFEAT --> [*]
```

`startBattle()` exige `turn == 0` puis appelle `beginTurn()`, qui incrémente le tour, vide les intents et l'horloge, et émet `TURN_STARTED`.

`submitPlans()` est le seul passage vers `RESOLVING`. Pour chaque entité vivante de `data.getAll()`, il vérifie la présence d'un plan, l'identité de son propriétaire, son budget via `budgetOf(entity)`, puis la validité de chaque cible selon `TargetType`. Les intents de toutes les entités sont ensuite rassemblés et triés :

1. `endTime` croissant ;
2. `speed` décroissante ;
3. ordre d'insertion pour les égalités parfaites, conservé par le tri stable de Java.

Toute erreur lève `IllegalArgumentException` et laisse le manager en `PLANNING`. Les plans des entités mortes sont ignorés ; chaque entité vivante doit avoir un plan, même vide. `update()` ne fait rien tant que l'état n'est pas `RESOLVING`.

## 5. Boucle de simulation

`BattleManager.update()` borne le `delta` à 0,25 s pour éviter qu'une longue pause ne déclenche des centaines de pas d'un coup, puis découpe en sous-pas de 1/120 s :

```java
float remaining = Math.min(Math.max(delta, 0f), MAX_FRAME_DELTA);
while (remaining > 0f && state == State.RESOLVING) {
    float step = Math.min(remaining, SIM_STEP);
    advance(step);
    remaining -= step;
}
```

Le sous-pas permet de traiter les changements de fenêtre et les résolutions dans l'ordre, même après un frame drop. `advance()` enchaîne les étapes suivantes :

```mermaid
flowchart TD
    A[clock.advance pas] --> B[émettre NOTCH_STARTED]
    B --> C[drain des appuis]
    C --> D[attribuer les bonus]
    D --> E[updateWindows transitions]
    E --> F[resolveDue effets]
    F --> G{partie terminée ?}
    G -- oui --> H[VICTOIRE ou DEFAITE]
    G -- non --> I{durée écoulée ?}
    I -- oui --> J[TURN_ENDED puis beginTurn]
    I -- non --> K[attendre le prochain update]
```

### Métronome et fin de tour

`NotchClock` sert de métronome et d'horloge du tour : `getNotch()` renvoie `min(notchesPerTurn, floor(time / notchDuration) + 1)` et `advance()` émet les repères franchis. Il détermine la fin du tour via `turnDuration()`, qui inclut la moitié finale de la fenêtre. Les centres des instants de timing viennent de `ActionIntent.endTime` ; les effets deviennent dus à `endTime + windowHalfWidth` et sont appliqués au premier sous-pas suivant. Cela laisse la fenêtre entière ouverte tout en conservant l'ordre des actions.

### Attribution des bonus

`findOpenIntent()` cherche un intent non résolu dont l'acteur correspond à l'appui et dont `endTime` vérifie `abs(press.time - endTime) <= windowHalfWidth`. `tierFor()` retourne `PERFECT` si l'écart est inférieur ou égal à `windowHalfWidth × perfectRatio`, sinon `GOOD`. Les touches non associées à un personnage sont ignorées. L'IA ne reçoit pas d'entrée ni de bonus (`NONE`), mais ses effets attendent le même délai commun que ceux des personnages joueurs.

### Résolution

`resolveDue()` parcourt les intents triés. Une action n'est due qu'à `endTime + windowHalfWidth`. Deux cas d'annulation sont vérifiés avant d'appliquer l'effet :

- acteur mort → l'action est marquée annulée sans effet ;
- cible morte → `findReplacement()` cherche le premier vivant du même camp pour une action `ALLY` ou `ENEMY`, ou l'acteur lui-même pour `SELF` ; s'il n'y en a pas, l'action est annulée ;
- sinon, le résultat est choisi : bonus mémorisé ou `MISS` pour un joueur, `NONE` pour l'IA, puis l'effet est appliqué.

Chaque annulation émet `ACTION_CANCELLED` avec une raison lisible. Après `resolve()`, le manager émet `ACTION_RESOLVED`, puis `ENTITY_DIED` si la cible est tombée, puis `BATTLE_ENDED` si `checkBattleEnd()` détecte une équipe éteinte. Les autres intents du tour sont alors annulés. L'ordre de vérification donne la priorité à la défaite si les deux équipes tombent sur la même résolution.

## 6. Événements et présentation

Les événements sont empilés dans une `ArrayDeque` et récupérés par `drainEvents()`. Cette file est le seul canal du moteur vers l'interface : aucun appel direct du manager vers le HUD.

```mermaid
sequenceDiagram
    participant E as BattleScreen
    participant M as BattleManager
    participant H as BattleHud
    participant I as BattleInput
    E->>M: update(delta)
    M->>M: sous-pas, repères, résolution
    M-->>H: drainEvents()
    E->>H: refresh()
    H->>H: met à jour labels et repères
    E->>H: keyDown(code) via InputProcessor
    alt phase RESOLVING
        H->>I: press(code, manager.getTime())
    else phase PLANNING
        H->>H: 1/2/3, fleches, Entree, Espace
        H->>M: submitPlans(plans joueurs + plans IA)
    end
```

`BattleScreen` reçoit une `Supplier<BattleData>`, une action de retour et, facultativement, un callback de résultat. L'écran ne dépend donc pas de `BattleFactory` ni du mode de carte qui l'a lancé. `show()` crée le skin, le `Stage` et un nouveau manager à partir de la fabrique ; `hide()` libère les ressources et retire son `InputProcessor`. `R` recrée le combat depuis cette même fabrique, `Échap` déclenche le retour, et le résultat final est transmis une seule fois au callback. L'écran qui reprend la main réinstalle son propre gestionnaire d'entrées dans `show()`.

`bindTimingKeys()` associe J, K, L et `;` aux membres du groupe dans leur ordre dans `BattleData`. `render()` applique l'ordre `update → refresh → act → draw`, donc le HUD affiche toujours l'état après simulation. `BattleScreen` implémente `InputProcessor` et délègue les commandes de combat au HUD.

`BattleHud.refresh()` commence par vider la file d'événements, puis détecte un changement de tour pour reconstruire ses plans. En planification, le budget affiché vient de `manager.budgetOf(hero)` ; `finishHero()` construit les plans IA et les soumet avec les plans joueurs. Les actions sont décrites en secondes (`0.00s->1.20s`) ; ces valeurs décrivent l'intervalle et l'instant de timing, pas l'instant d'application de l'effet. La timeline garde ses repères de 0,6 s comme graduations.

`BattleSkin.create()` construit un `Skin` en code avec un `BitmapFont` par défaut, une palette de couleurs et des pixels 1×1 utilisés pour dessiner les panneaux et la timeline. Ce choix évite de charger `ui/uiskin.json`, dont les fichiers `.fnt` référencent un `font.png` absent du dépôt. Aucun sprite de combattant, d'arène ou d'impact n'est encore affiché.

Pour tester le combat : lancer `./gradlew lwjgl3:run`, puis appuyer sur `B` depuis `FirstScreen`. Les commandes du HUD sont récapitulées dans le [guide des règles](turn-based-system.md). `FirstScreen` fournit une fabrique de combat et une action qui réaffiche l'écran courant au retour ; elle libère ses ressources lorsqu'elle est masquée et les recrée lorsqu'elle réapparaît.

## 7. Vérification

La configuration Gradle applique `useJUnitPlatform()` à la tâche `test` standard, et `battleTest` n'est plus qu'un alias. Les commandes de référence sont :

```bash
./gradlew :core:test
./gradlew build
./gradlew lwjgl3:run
```

Les tests sont headless : ils injectent une `BattleConfig` courte et appellent `manager.update()` en boucle. Ils couvrent l'horloge et les rattrapages de frame, le budget par vitesse, les instants continus, l'ordre de résolution par vitesse puis insertion, le retarget, l'annulation sur mort de l'acteur, les paliers de timing et les appuis en début et fin de fenêtre, les plans invalides et l'absence de bonus côté IA. Lancer `./gradlew :core:test` pour exécuter la suite.

## 8. Limites connues et évolutions possibles

- Les événements ne pilotent pour l'instant que du texte : aucune animation, aucun son, aucune visualisation de l'impact. Leur file n'est pas poolée.
- `BattleTimeline` redessine les voies et les marqueurs à chaque frame ; la représentation est conçue pour la petite bataille de démonstration, sans sprites ni animations.
- Le HUD propose trois actions codées en dur dans `BattleActions` ; le moteur, lui, accepte n'importe quelle implémentation de `BattleAction`.
- Le tri des intents est linéaire à chaque soumission, pas à chaque sous-pas : le coût reste trivial à cette échelle.
- L'équilibrage avec `R = 8` doit être rejoué : les ennemis rapides agissent désormais plus souvent, et la Brute est limitée à une seule action courte par tour.
- Pas de gamepad, de sauvegarde de bataille ni de tap tempo. `Retour arrière` efface tout le plan du personnage en cours ; il n'est pas possible d'annuler uniquement la dernière action ajoutée. La fenêtre unique à trois paliers est volontairement minimale.
