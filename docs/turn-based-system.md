# Combat à tour par tour et notches

Ce guide explique les règles visibles en jeu. Pour leur implémentation, voir le [guide technique](turn-based-system-technical.md).
Pour un parcours de lecture rapide et une légende de l'interface, voir le [guide express du combat](guide-lecture-combat.md).

## L'idée en bref

Chaque tour comporte deux temps :

1. **Planifier** les actions de chaque personnage et leurs cibles.
2. **Regarder la résolution** sur une timeline commune et appuyer au bon moment pour obtenir un bonus.

Les plans sont verrouillés au début de la résolution. Le timing améliore une action, mais ne l'annule jamais.

## Les notches et la vitesse

Une **notch** est une unité de coût d'action — pas une image ni une touche à presser. Les actions consomment un nombre entier de notches, et la vitesse d'un combattant détermine son budget ainsi que le moment où ses actions arrivent.

Les valeurs de référence sont :

- **7 notches** dans un tour de référence ;
- **0,6 seconde** par notch de référence, soit 4,2 secondes d'accrétion ;
- **vitesse de référence 8** : un combattant à cette vitesse dispose de 7 notches.

Le budget est `floor(7 × vitesse / 8)`. Par exemple, une vitesse de 12 donne 10 notches ; une vitesse de 4 en donne 3. La durée d'un tour est de **4,32 secondes** : les 0,12 seconde finales permettent de terminer la fenêtre de timing de la dernière action.

## Déroulement d'un tour

### 1. Planification

Le joueur choisit les actions de chacun de ses personnages vivants, dans l'ordre, puis confirme le plan. Chaque action a un coût et une cible ; le coût total ne peut pas dépasser le budget du personnage. Dans le prototype, `Coup rapide` coûte 2 notches, `Frappe lourde` 4 et `Soin` 3. L'IA prépare ensuite les plans ennemis. Une fois la résolution lancée, les choix ne sont plus modifiables.

### 2. Timing et résolution

Les actions prennent place sur une timeline partagée. Pour une action qui termine un cumul de `C` notches, son **instant de timing** est :

```text
instant de timing = C × 0,6 × 8 / vitesse  (secondes)
```

Une fenêtre de **240 ms**, centrée sur cet instant, s'ouvre pour les actions des personnages joueurs. L'effet de toutes les actions est appliqué à la fermeture de la fenêtre, environ **120 ms après son centre** (au premier pas de simulation qui suit). Attendre sa fermeture permet de prendre en compte un appui dans toute la fenêtre et de préserver l'ordre des actions simultanées.

### 3. Fin du tour

Après 4,32 secondes, un nouveau tour commence avec une nouvelle phase de planification. Le combat s'arrête si tous les membres d'une équipe sont K.-O.

## Bonus de timing

Le premier appui valide de la touche du personnage pendant sa fenêtre fixe le bonus :

| Résultat | Moment de l'appui | Effet |
|---|---|---:|
| `PERFECT` | Dans les 40 % centraux de la fenêtre (±48 ms autour du centre) | ×1,5 |
| `GOOD` | Dans le reste de la fenêtre | ×1,2 |
| `MISS` | Aucun appui valide | ×1,0 |

Un appui hors fenêtre est ignoré. L'action se produit quand même avec l'effet de base si aucun appui valide n'est reçu. Les ennemis n'ont pas d'entrée de timing et ne reçoivent aucun bonus (`NONE`). Le combat n'utilise pas de hasard.

## Exemple : une action de coût 3

Le tableau distingue **l'instant de timing** de l'échéance théorique de l'effet. Le moteur applique l'effet au premier pas de simulation qui suit cette échéance. Les budgets indiqués sont ceux du tour entier.

| Combattant | Vitesse | Budget | Instant de timing | Échéance de l'effet |
|---|---:|---:|---:|---:|
| Cyr | 12 | 10 | 1,20 s | 1,32 s |
| Aria | 10 | 8 | 1,44 s | 1,56 s |
| Bram | 8 | 7 | 1,80 s | 1,92 s |
| Gobelin | 6 | 5 | 2,40 s | 2,52 s |
| Brute | 4 | 3 | 3,60 s | 3,72 s |

Une vitesse plus élevée donne donc un budget supérieur et fait arriver les actions plus tôt.

## Cibles et ordre de résolution

- Si deux actions ont le même instant de timing, la plus rapide résout en premier ; en cas d'égalité, l'ordre de planification départage (groupe joueur, puis ennemis).
- Si l'acteur est K.-O. avant l'application de son effet, son action est annulée.
- Si une cible alliée ou ennemie choisie est K.-O., l'action vise le premier membre vivant du même camp. Une action sur soi-même garde l'acteur comme cible. Si aucune cible appropriée n'est disponible, l'action est annulée.

## Tester le combat

Depuis la racine du dépôt, lancer `./gradlew lwjgl3:run`, puis appuyer sur **B** à l'écran initial.

| Commandes | Action |
|---|---|
| `1`, `2`, `3` | Choisir une action |
| `←`, `→` | Changer de cible |
| `Entrée` | Ajouter l'action au plan du personnage |
| `Espace` | Valider ce personnage ; après le dernier, lancer la résolution |
| `Retour arrière` | Effacer le plan du personnage en cours |
| `J`, `K`, `L`, `;` | Tenter le bonus de timing du personnage associé |
| `R` | Recommencer le combat de démonstration |
| `Échap` | Revenir à l'écran qui a lancé le combat |

Les touches de timing sont associées aux personnages du groupe dans l'ordre affiché. L'interface de test est volontairement minimaliste et sans sprites : elle affiche une voie par combattant, les actions et leurs cibles, les fenêtres de timing, les PV et le curseur de temps commun.
