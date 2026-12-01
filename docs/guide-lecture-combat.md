# Guide express : lire et tester le combat

Ce guide indique où trouver chaque information et comment lire l'interface de combat.

## Par où commencer ?

| Je veux… | À lire |
|---|---|
| Lancer le prototype et connaître les touches | [README — Combat](../README.md#combat) |
| Comprendre les règles, les notches et les bonus | [Guide des règles](turn-based-system.md) |
| Comprendre les classes et le déroulement de la simulation | [Guide technique](turn-based-system-technical.md) |
| Réfléchir à la visibilité et au contre-jeu des intentions ennemies | [Questions de conception](intentions-ennemies-questionnements.md) |
| Modifier le rendu de la timeline | `battle/ui/BattleTimeline.java` |
| Modifier les textes et commandes du HUD | `battle/ui/BattleHud.java` |
| Modifier les couleurs et les textures temporaires | `battle/ui/BattleSkin.java` |
| Modifier le cycle de vie ou le retour vers la carte | `screen/BattleScreen.java` |
| Modifier les actions, le temps ou leur résolution | `battle/BattleManager.java`, `BattleConfig.java`, `TurnPlan.java` |

Les chemins de code ci-dessus sont sous `core/src/main/java/com/onyxleroy/sevendemiurges/`.

## Lire l'écran de combat

### En haut

- **Tour et phase** : indique si le jeu attend la planification, résout les actions ou a terminé le combat.
- **Personnage, action, cible et budget** : résumé du choix courant pendant la planification.
- **Temps et fenêtres actives** : pendant la résolution, indique la progression du tour et les personnages dont la fenêtre de timing est ouverte.

### Timeline

- Chaque ligne correspond à un combattant. `P` désigne le groupe joueur, `E` les ennemis ; le nombre à côté du nom indique les PV actuels et maximums.
- Les repères numérotés sont les notches. Le nombre après chaque repère est le temps en secondes : par exemple `2  0.6` désigne la deuxième notch, à 0,6 s.
- Une **barre** représente la durée planifiée de l'action. Son libellé est affiché dans la barre lorsqu'il y a assez de place.
- Le **lien vertical** relie l'action à sa cible.
- La **fenêtre bleue** est la fenêtre de timing joueur ; sa partie **jaune** correspond à la zone `PERFECT`.
- Le **curseur blanc** suit le temps simulé. La ligne claire à 4,20 s marque la fin de l'accrétion ; l'indicateur supérieur va jusqu'à 4,32 s pour inclure la fin de la dernière fenêtre.
- À la résolution, `P/G/M/AI` indiquent `PERFECT`, `GOOD`, `MISS` ou l'absence de bonus côté IA. `X` indique une action annulée.

### Journal

Le journal montre les actions résolues, les bonus obtenus, les K.-O. et les annulations. Il complète la timeline : le marqueur montre **quand** l'action arrive, le journal indique **ce qui s'est passé**.

## Commandes

- **Planification** : `1/2/3` choisit l'action, les flèches changent la cible, `Entrée` ajoute l'action, `Espace` confirme le personnage, `Retour arrière` efface son plan.
- **Résolution** : `J/K/L/;` sont les touches de timing des personnages du groupe, dans l'ordre affiché.
- **À tout moment** : `R` recommence le combat de démonstration ; `Échap` revient à l'écran précédent.

Lancer le test avec `./gradlew lwjgl3:run`, puis appuyer sur `B` depuis l'écran initial. Pour les détails des règles et des bonus, consulter le [guide des règles](turn-based-system.md).
