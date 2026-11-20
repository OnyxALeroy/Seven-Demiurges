# Système de combat à notches

Pour l'implémentation en code, voir [`turn-based-system-technical.md`](turn-based-system-technical.md).

## Principe

Un tour dure **7 notches**. Chaque entité (joueur ou IA) dispose de son propre budget de 7 notches et planifie une file d'actions dont le coût total ne doit pas dépasser ce budget. Les actions de toutes les entités s'exécutent en parallèle sur une timeline commune.

## Déroulé d'un tour

1. **Planification** : le joueur choisit, pour chacun de ses personnages, une séquence d'actions et leurs cibles. L'IA construit les plans ennemis de la même manière. Aucune action ne peut être modifiée ensuite.
2. **Résolution** : le temps avance notch par notch. Une action résout à la fin de son coût (ex. une action de coût 3 commencée au notch 1 résout au notch 3). Un personnage ne peut pas entamer une nouvelle action avant la fin de la précédente.
3. **Input** : peu avant la résolution d'une action joueur, une fenêtre de ~240 ms s'ouvre. Une touche est associée à chaque personnage jouable (3 ou 4). Le premier appui valide lors de la fenêtre attribue un palier de bonus.
4. **Fin de tour** : au bout de la 7e notch, on recommence une phase de planification, sauf si une équipe est éteinte.

## Bonus de timing

Le timing ne fait que **bonus** : l'action résout toujours, même sans input.

| Palier | Condition | Multiplicateur |
|---|---|---|
| `PERFECT` | appui dans les 40 % centraux de la fenêtre | x1.5 |
| `GOOD` | appui ailleurs dans la fenêtre | x1.2 |
| `MISS` | aucun appui ou appui hors fenêtre | x1.0 |

L'IA n'a **aucun input et aucun bonus** : ses actions résolvent toujours à l'effet de base (`NONE`). Aucun hasard n'intervient dans la simulation.

## Règles de résolution

- Deux actions qui résolvent sur la même notch sont traitées dans l'ordre de planification (équipe joueur d'abord, puis ennemis, dans l'ordre d'insertion). L'attribut `speed` existe mais n'est **pas utilisé** pour l'instant.
- Si l'acteur meurt avant la fin de son action, l'action est annulée.
- Si la cible meurt avant la résolution, une autre cible vivante du même type est choisie ; à défaut, l'action est annulée.
- Une action coûtant plus que le budget restant ne peut pas être planifiée.
- Une bataille sans ennemis ni alliés ne peut pas être gagnée par défaut : la partie démarre avec des effectifs non vides.

## Architecture

- **Simulation** (`battle/`) : indépendante de libGDX, avance par `update(delta)` avec sous-pas fixes, émet des événements. Testable en JUnit sans écran.
- **Présentation** (`screen/`, `battle/ui/`) : Scene2D + `uiskin`, timeline de 7 notches, fenêtres d'input, PV et rappel des touches.
- `TurnQueue` n'est plus utilisé : l'ordre découle du coût des actions et de la timeline.

## Paramètres

Définis dans `BattleConfig` : nombre de notches (7), durée d'une notch (0.6 s), largeur de la fenêtre d'input (0.24 s), ratio `PERFECT` (0.4). La durée d'un tour est donc `7 * 0.6 + 0.12` s, la queue de 0.12 s permettant d'appuyer après la dernière résolution.
