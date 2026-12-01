# Intentions ennemies : questions de conception

> Note de réflexion — les points ci-dessous sont ouverts ; ils ne constituent pas encore des règles décidées.

## Hypothèse de départ

Rendre visibles les actions ennemies dans la timeline permettrait au joueur de planifier autour des menaces : agir avant une attaque, soigner sa cible ou préparer une défense. Des inputs pendant la résolution pourraient ensuite permettre d'esquiver une attaque ou d'en réduire les dégâts.

Le prototype possède déjà une première forme de prévisualisation : l'IA ennemie construit des plans déterministes pendant la planification, et la timeline peut les afficher. Aujourd'hui, l'IA choisit des frappes selon son budget et vise le premier membre vivant du groupe. Les attaques spéciales, défenses et esquives restent à concevoir.

## Questions à trancher

### 1. Que révèle exactement l'intention ?

- Le joueur voit-il l'action précise, sa cible et son instant d'impact, ou seulement un type de menace et une plage temporelle ?
- Une attaque annoncée est-elle toujours certaine ? Peut-elle changer de cible, être interrompue ou être remplacée ?
- Si les informations sont partielles, lesquelles sont nécessaires pour que la planification reste informée plutôt que devinée ?

Une annonce exacte est lisible et vérifiable. Elle peut toutefois rendre chaque tour entièrement calculable si les choix ennemis restent eux aussi déterministes.

### 2. Quelles réponses tactiques l'annonce permet-elle ?

- Peut-on mettre l'ennemi K.-O. avant son attaque ?
- Peut-on protéger ou soigner la cible avant l'impact ?
- Existe-t-il des actions qui déplacent l'instant d'attaque, interrompent l'ennemi ou changent sa cible ?
- Que se passe-t-il lorsqu'une menace est visible, mais qu'aucune réponse disponible ne peut l'éviter ?

Une attaque télégraphiée crée une attente de contre-jeu. Si l'interface annonce une mort probable sans offrir de réponse compréhensible, l'information risque surtout d'augmenter la frustration.

### 3. Quel rôle donner aux inputs défensifs ?

- L'input défensif remplace-t-il la défense planifiée, ou améliore-t-il une protection déjà choisie ?
- En cas d'échec, l'attaque inflige-t-elle ses dégâts complets, des dégâts réduits, ou un autre effet ?
- L'appui est-il déclenché par le personnage visé, par un personnage choisi à l'avance ou par tout le groupe ?

Il faut éviter que les réflexes rendent la planification secondaire. Une piste à tester serait une réponse fiable par l'action planifiée, améliorée par un input réussi, sans faire systématiquement de l'échec un événement létal.

### 4. Comment gérer les fenêtres simultanées ?

Un personnage peut déjà avoir une fenêtre pour améliorer sa propre action. Que se passe-t-il si cette fenêtre chevauche une esquive ? Et si plusieurs alliés sont attaqués presque simultanément ?

- Un même appui peut-il valider plusieurs fenêtres ?
- Chaque personnage conserve-t-il une seule touche, ou faut-il une touche défensive distincte ?
- Comment l'interface indique-t-elle quelle touche est prioritaire quand plusieurs fenêtres sont actives ?
- Quel est le résultat d'une saisie en retard, ambiguë ou adressée au mauvais personnage ?

Cette question est centrale : des fenêtres indépendamment compréhensibles peuvent devenir difficiles à jouer dès qu'elles se superposent.

### 5. Que deviennent les intentions quand le combat change ?

- Si la cible prévue est K.-O., l'attaque est-elle annulée ou retargetée ?
- Si elle est retargetée, la nouvelle cible est-elle annoncée immédiatement ?
- Si l'ennemi est interrompu ou neutralisé, ses actions restantes disparaissent-elles de la timeline avec une explication ?
- Une intention déjà affichée peut-elle changer après le début de la résolution ?

L'affichage doit rester une source fiable. Toute modification devrait être visible et attribuable à un événement de jeu, pas apparaître comme une incohérence entre le plan et son résultat.

### 6. Quel niveau de prévisibilité est souhaité ?

Si les actions, cibles et timings sont tous révélés, et que l'IA ne change jamais ses plans, les combats peuvent devenir des puzzles déterministes. Cela peut être satisfaisant, mais peut aussi encourager une solution répétée.

- La variété doit-elle venir des intentions ennemies, des compositions et des vitesses, ou des outils du joueur ?
- Faut-il distinguer les attaques ordinaires, entièrement annoncées, des capacités spéciales moins prévisibles mais clairement signalées ?
- L'IA doit-elle s'engager sur les actions montrées, ou peut-elle adapter son plan ?

Quelle que soit la réponse, une action affichée comme prévue devrait correspondre à celle qui sera réellement exécutée, sauf changement explicite et compréhensible.

### 7. Comment garder la timeline lisible ?

La grille devra représenter les acteurs, les actions, les cibles, les fenêtres offensives et défensives, les impacts et leurs résultats. Il faudra définir une hiérarchie visuelle : menace imminente, cible et réponse possible devraient ressortir avant les détails secondaires.

Les couleurs seules ne suffiront pas. Chaque type de fenêtre ou d'action devrait aussi avoir un libellé, un symbole ou une forme reconnaissable, et l'affichage devrait rester interprétable quand plusieurs éléments se chevauchent.

## Expérience minimale à essayer

Introduire un seul ennemi avec une attaque annoncée contre un allié, puis comparer deux réponses :

1. planifier une action qui soigne, protège ou neutralise l'ennemi avant l'impact ;
2. si l'attaque arrive, tenter un input défensif qui réduit ses dégâts.

Pendant l'essai, vérifier que le joueur peut répondre sans consulter une explication externe :

- comprend qui sera attaqué et quand ;
- voit au moins une réponse pertinente dans son plan ;
- identifie quelle touche déclenche l'input défensif ;
- comprend le résultat d'une réussite comme d'un échec ;
- peut distinguer sans ambiguïté la fenêtre défensive de ses inputs offensifs.

Pour le contexte actuel, voir le [guide des règles](turn-based-system.md), le [guide technique](turn-based-system-technical.md) et le [guide express de l'interface](guide-lecture-combat.md).
