# Architecture technique du système de combat à notches

Ce document complète [`turn-based-system.md`](turn-based-system.md). Le premier décrit les **règles de jeu** ; celui-ci décrit **comment c'est implémenté**, où sont les responsabilités et pourquoi certains choix ont été faits.

## 1. Principes directeurs

- **Simulation et présentation sont séparées.** Le package `battle/` n'instancie ni `Stage`, ni `SpriteBatch`, ni `Skin`. Il avance via `update(float delta)` et émet des événements. `screen/` et `battle/ui/` font le rendu et transmettent les entrées.
- **Le temps est simulé, pas attendu.** Il n'y a ni `Thread`, ni `Timer`, ni `sleep` : le temps du combat est un accumulateur alimenté par le `delta` du rendu libGDX.
- **La vitesse pilote l'accrétion des notches.** Chaque entité gagne des notches en continu selon `speed` ; le nombre d'actions possibles et leur instant de résolution en découlent.
- **Aucun hasard.** Pas de RNG, pas de `Math.random()`, pas d'IA aléatoire. Deux exécutions avec les mêmes plans et les mêmes appuis produisent exactement le même résultat.
- **Les données vivantes sont peu nombreuses et explicites.** Les valeurs de configuration et les messages sont des `record` ; seul l'état en cours de résolution est mutable.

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

`BattleConfig` est un `record` à cinq composantes : `notchesPerTurn`, `notchDuration`, `inputWindow`, `perfectRatio` et `referenceSpeed`. Un constructeur à quatre arguments conserve `referenceSpeed = 8` pour les appels existants. Le constructeur compact refuse les valeurs incohérentes, notamment une vitesse de référence nulle.

Les dérivées sont calculées à la volée :

- `windowHalfWidth()` = `inputWindow / 2`.
- `notchTime(n)` = `n × notchDuration`, uniquement utilisé par le métronome.
- `turnDuration()` = `notchesPerTurn × notchDuration + windowHalfWidth()`.
- `notchRate(speed)` = `speed / (referenceSpeed × notchDuration)` notches par seconde.
- `budgetFor(speed)` = `floor(notchesPerTurn × speed / referenceSpeed)`.
- `endTime(cumulativeCost, speed)` = `cumulativeCost / notchRate(speed)`.

Avec les valeurs par défaut, `notchRate(speed) = speed / 4,8` et `budgetFor(speed) = floor(7 × speed / 8)`. Cyr (12) a donc 10 notches et résout un coût 3 en 1,20 s, tandis que la Brute (4) a 3 notches et résout le même coût en 3,60 s.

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
    end   = endTime(suivant, speed) // instant de timing ; résolution après fermeture de la fenêtre
    cumul = suivant
```

Les actions d'un même acteur ne se chevauchent jamais, mais les acteurs partagent la même timeline continue. `endTime` désigne le centre de la fenêtre de timing et l'effet de toute action est appliqué à sa fermeture (`endTime + windowHalfWidth`), ce qui conserve l'ordre prévu entre actions simultanées. `ActionIntent` est mutable par nécessité : `setTarget()` gère le retarget, `setBonus()` enregistre le timing, `markResolved()` garantit qu'une action ne résout qu'une fois. Ses champs `startTime` et `endTime` sont des flottants exprimés en secondes.

### Actions et bonus

`BattleAction` définit quatre méthodes : `label()`, `notchCost()`, `targetType()` et `resolve(user, target, bonus)`. `SimpleBattleAction.resolve()` calcule `round(power × bonus.multiplier())` et appelle `takeDamage()` ou `heal()` selon son flag.

`BonusTier` distingue `MISS` et `NONE`. Les deux ont un multiplicateur de `1.0`, mais leur sémantique diffère : `MISS` signifie « joueur sans appui valide », `NONE` signifie « action de l'IA, aucun input n'est prévu ». `PERFECT` vaut `1.5` et `GOOD` vaut `1.2`.

### Événements et entrées

`BattleEvent` est un `record` à huit champs dont la plupart sont `null` selon le type. Des factories statiques (`turnStarted`, `notchStarted`, `windowOpened`, `actionResolved`, `entityDied`…) évitent aux appelateurs de construire ces objets à la main. Les champs non utilisés restent `null` : c'est un choix de simplicité, pas un modèle d'événements typé par sous-classes.

`BattleInput` définit `Press(keyCode, entity, time)`. `bind()` associe un code de touche à une entité, `press()` ajoute un appui horodaté dans une `ArrayDeque`, `drain()` vide la file. Le timestamp est fourni par l'appelant : la simulation ne lit jamais `Gdx.input` directement.

## 4. Machine à états

```mermaid
stateDiagram-v2
    [*] --> PLANNING: startBattle() / beginTurn()
    PLANNING --> RESOLVING: submitPlans(plans)
    RESOLVING --> BATTLE_END: checkBattleEnd()
    RESOLVING --> PLANNING: durée du tour écoulée / beginTurn()
    BATTLE_END --> [*]
```

`startBattle()` exige `turn == 0` puis appelle `beginTurn()`, qui incrémente le tour, vide les intents et l'horloge, et émet `TURN_STARTED`.

`submitPlans()` est le seul passage vers `RESOLVING`. Pour chaque entité vivante de `data.getAll()`, il vérifie la présence d'un plan, son propriétaire, son budget via `budgetOf(entity)`, puis la validité de chaque cible selon `TargetType`. Les intents de toutes les entités sont ensuite rassemblés et triés :

1. `endTime` croissant ;
2. `speed` décroissante ;
3. ordre d'insertion pour les égalités parfaites, conservé par le tri stable de Java.

Toute erreur lève `IllegalArgumentException` et laisse le manager en `PLANNING`. `update()` ne fait rien tant que l'état n'est pas `RESOLVING`.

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

Le sous-pas garantit que les transitions de fenêtre et les résolutions restent ordonnées même après un frame drop. `advance()` enchaîne cinq étapes :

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

`NotchClock` conserve son rôle de repère : `getNotch()` renvoie `min(7, floor(time / notchDuration) + 1)` et `advance()` émet les repères franchis. Il détermine aussi la fin du tour via `turnDuration()`, qui inclut la queue de fin de dernière fenêtre. Les instants de timing viennent de `ActionIntent.endTime` ; le moteur applique les effets à `endTime + windowHalfWidth` pour laisser la fenêtre entière ouverte et conserver l'ordre prévu entre les actions.

### Attribution des bonus

`findOpenIntent()` cherche un intent non résolu dont l'acteur correspond à l'appui et dont `endTime` vérifie `|press.time() - endTime| <= windowHalfWidth`. `tierFor()` retourne `PERFECT` si l'écart est inférieur à `windowHalfWidth × perfectRatio`, sinon `GOOD`. Le premier appui valide gagne grâce au test `!intent.hasBonus()` ; les touches non bindées sont ignorées par `BattleInput.press()`. Les effets attendent la fin de cette fenêtre afin que les appuis de sa moitié tardive soient pris en compte. L'IA n'obtient toujours aucun bonus.

### Résolution

`resolveDue()` parcourt les intents dans l'ordre trié décrit plus haut. Trois cas sont gérés avant d'appliquer l'effet :

- acteur mort → l'action est marquée résolue sans effet ;
- cible morte → `findReplacement()` cherche le premier vivant du même camp pour une action `ALLY` ou `ENEMY`, ou l'acteur lui-même pour `SELF` ; s'il n'y en a pas, l'action est annulée ;
- sinon, le bonus est choisi : `intent.getBonus()` ou `MISS` pour un joueur, `NONE` pour l'IA.

Après `resolve()`, le manager émet `ACTION_RESOLVED`, puis `ENTITY_DIED` si la cible est tombée, puis `BATTLE_ENDED` si `checkBattleEnd()` détecte une équipe éteinte. L'ordre de vérification donne la priorité à la défaite si les deux équipes tombent sur la même résolution.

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

`BattleScreen.show()` crée le skin, le manager, la bataille de démonstration et le `Stage`. `bindTimingKeys()` associe J, K, L et `;` aux membres du groupe dans leur ordre dans `BattleData`. `render()` applique strictement l'ordre `update → refresh → act → draw`, donc le HUD affiche toujours l'état après simulation. `BattleScreen` implémente `InputProcessor` et délègue `keyDown` au HUD.

`BattleHud.refresh()` commence par vider la file d'événements, puis détecte un changement de tour pour reconstruire ses plans. En phase de planification, le budget affiché et utilisé vient de `manager.budgetOf(hero)` ; `finishHero()` construit les plans IA via `AIController.buildPlans(data, config)` et soumet l'ensemble. Les actions sont décrites en secondes (`0.00s->1.20s`) plutôt qu'en bornes de notches, et la timeline garde ses repères de 0,6 s comme simples graduations.

`BattleSkin.create()` construit un `Skin` en code avec un `BitmapFont` par défaut et un drawable 1×1 teinté. Ce choix évite de charger `ui/uiskin.json`, dont les fichiers `.fnt` référencent un `font.png` absent du dépôt.

`FirstScreen.render()` teste `isKeyJustPressed(B)`, remplace l'écran courant et libère ses ressources.

## 7. Vérification

La configuration Gradle applique `useJUnitPlatform()` à la tâche `test` standard, et `battleTest` n'est plus qu'un alias. Les commandes de référence sont :

```bash
./gradlew :core:test
./gradlew build
./gradlew lwjgl3:run
```

Les tests sont headless : ils injectent une `BattleConfig` courte et appellent `manager.update()` en boucle. Ils couvrent l'horloge et les rattrapages de frame, le budget par vitesse, les instants continus, l'ordre de résolution par vitesse puis insertion, le retarget, l'annulation sur mort de l'acteur, les trois paliers de timing, les appuis hors fenêtre, les plans manquants ou invalides, et l'absence de bonus côté IA. La suite comporte 30 tests, tous verts.

## 8. Limites connues et évolutions possibles

- Les événements ne pilotent pour l'instant que du texte : aucune animation, aucun son, aucune visualisation de l'impact. Leur file n'est pas poolée.
- `BattleHud.rebuildRows()` recrée les labels à chaque frame. C'est simple et suffisant pour six combattants, mais ce serait le premier point à optimiser pour une vraie interface.
- Le HUD propose trois actions codées en dur dans `BattleActions` ; le moteur, lui, accepte n'importe quelle implémentation de `BattleAction`.
- Le tri des intents est linéaire à chaque soumission, pas à chaque sous-pas : le coût reste trivial à cette échelle.
- L'équilibrage avec `R = 8` doit être rejoué : les ennemis rapides agissent désormais plus souvent, et la Brute est limitée à une seule action courte par tour.
- Pas de gamepad, pas de sauvegarde de bataille, pas d'annulation de plan, pas de tap tempo : la fenêtre unique à trois paliers est volontairement le minimum jouable.
