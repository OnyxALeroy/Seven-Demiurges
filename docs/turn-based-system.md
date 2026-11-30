# Système de combat à notches

Pour l'implémentation en code, voir [`turn-based-system-technical.md`](turn-based-system-technical.md).

## Principe

Un tour dure **7 notches de référence**, soit 4,2 s d'accrétion plus une queue de 0,12 s pour la dernière fenêtre d'input. Chaque entité (joueur ou IA) gagne des notches à un rythme continu proportionnel à sa `speed` : une vitesse de référence `R = 8` gagne une notch par tranche de 0,6 s. Le budget d'une entité pour le tour est `floor(7 * speed / 8)`, plafonné à ce qu'elle peut réellement accumuler. Les actions de toutes les entités s'exécutent sur une timeline commune continue.

## Déroulé d'un tour

1. **Planification** : le joueur choisit, pour chacun de ses personnages, une séquence d'actions et leurs cibles. L'IA construit les plans ennemis de la même manière. La file est plafonnée au budget de l'entité ; aucune action ne peut être modifiée ensuite.
2. **Résolution** : une action de coût cumulé `C` a son instant de timing à `C * 0.6 * 8 / speed`. Son effet est appliqué à la fermeture de la fenêtre de timing, soit 120 ms après cet instant. Un personnage ne peut pas entamer une nouvelle action avant la fin de la précédente. Les repères de 0,6 s restent affichés, mais les actions se placent librement entre eux.
3. **Input** : une fenêtre de ~240 ms centrée sur l'instant de timing d'une action joueur. Une touche est associée à chaque personnage jouable (3 ou 4). Le premier appui valide dans toute la fenêtre attribue un palier de bonus.
4. **Fin de tour** : à la fin de la durée fixe du tour, on recommence une phase de planification, sauf si une équipe est éteinte.

## Bonus de timing

Le timing ne fait que **bonus** : l'action résout toujours, même sans input.

- `PERFECT` : appui dans les 40 % centraux de la fenêtre, multiplicateur x1.5.
- `GOOD` : appui ailleurs dans la fenêtre, multiplicateur x1.2.
- `MISS` : aucun appui ou appui hors fenêtre, multiplicateur x1.0.

L'IA n'a **aucun input et aucun bonus** : ses actions résolvent toujours à l'effet de base (`NONE`). Aucun hasard n'intervient dans la simulation.

## Règles de résolution

- Deux actions qui résolvent au même instant sont traitées par **vitesse décroissante**, puis par ordre d'insertion (équipe joueur d'abord, puis ennemis) en cas d'égalité.
- Si l'acteur meurt avant la fin de son action, l'action est annulée.
- Si la cible meurt avant la résolution, une autre cible vivante du même type est choisie ; à défaut, l'action est annulée.
- Une action coûtant plus que le budget restant ne peut pas être planifiée.
- Une bataille sans ennemis ni alliés ne peut pas être gagnée par défaut : la partie démarre avec des effectifs non vides.

## Exemple avec les personnages de démonstration

Avec `R = 8` et une action de coût 3 :

- Cyr (`speed` 12) : budget 10, résolution en 1,20 s.
- Aria (`speed` 10) : budget 8, résolution en 1,44 s.
- Bram (`speed` 8) : budget 7, résolution en 1,80 s.
- Gobelin (`speed` 6) : budget 5, résolution en 2,40 s.
- Brute (`speed` 4) : budget 3, résolution en 3,60 s.

## Architecture

- **Simulation** (`battle/`) : indépendante de libGDX, avance par `update(delta)` avec sous-pas fixes, émet des événements. Testable en JUnit sans écran.
- **Présentation** (`screen/`, `battle/ui/`) : Scene2D + skin construit en code, timeline de repères, instants d'action en secondes, fenêtres d'input, PV et rappel des touches.
- `NotchClock` ne fait plus que cadencer les repères et la fin de tour ; le rythme des actions vient de `BattleConfig.notchRate(speed)`.

## Paramètres

Définis dans `BattleConfig` : nombre de notches de référence (7), durée d'une notch (0,6 s), largeur de la fenêtre d'input (0,24 s), ratio `PERFECT` (0,4) et vitesse de référence (8). La durée d'un tour reste `7 * 0.6 + 0.12` s ; le budget de chaque entité est calculé à partir de sa vitesse et de `referenceSpeed`.
