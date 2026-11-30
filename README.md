# SevenDemiurges

A [libGDX](https://libgdx.com/) project generated with [gdx-liftoff](https://github.com/libgdx/gdx-liftoff).

This project was generated with a template including simple application launchers and a main class extending `Game` that sets the first screen.

## Platforms

- `core`: Main module with the application logic shared by all platforms.
- `lwjgl3`: Primary desktop platform using LWJGL3; was called 'desktop' in older docs.

## Gradle

This project uses [Gradle](https://gradle.org/) to manage dependencies.
The Gradle wrapper was included, so you can run Gradle tasks using `gradlew.bat` or `./gradlew` commands.
Useful Gradle tasks and flags:

- `--continue`: when using this flag, errors will not stop the tasks from running.
- `--daemon`: thanks to this flag, Gradle daemon will be used to run chosen tasks.
- `--offline`: when using this flag, cached dependency archives will be used.
- `--refresh-dependencies`: this flag forces validation of all dependencies. Useful for snapshot versions.
- `build`: builds sources and archives of every project.
- `cleanEclipse`: removes Eclipse project data.
- `cleanIdea`: removes IntelliJ project data.
- `clean`: removes `build` folders, which store compiled classes and built archives.
- `eclipse`: generates Eclipse project data.
- `idea`: generates IntelliJ project data.
- `lwjgl3:jar`: builds application's runnable jar, which can be found at `lwjgl3/build/libs`.
- `lwjgl3:run`: starts the application.
- `test`: runs unit tests (JUnit 5).

## Combat

Le système de tour par tour à notches est décrit dans [`docs/turn-based-system.md`](docs/turn-based-system.md). Son architecture technique est détaillée dans [`docs/turn-based-system-technical.md`](docs/turn-based-system-technical.md).

Pour tester le prototype sur ordinateur :

1. Lancer `./gradlew lwjgl3:run`.
2. Depuis l'écran de la carte, appuyer sur `B` pour ouvrir le combat.
3. Pendant la planification, choisir une action avec `1`/`2`/`3`, changer de cible avec les flèches, ajouter l'action avec `Entrée`, puis valider le personnage avec `Espace`.
4. Pendant la résolution, utiliser `J`, `K`, `L` ou `;` pour tenter le bonus de timing du personnage correspondant.

`Retour arrière` efface le plan complet du personnage en cours. Les commandes détaillées et les règles sont dans le [guide du combat](docs/turn-based-system.md).

Note that most tasks that are not specific to a single project can be run with `name:` prefix, where the `name` should be replaced with the ID of a specific project.
For example, `core:clean` removes `build` folder only from the `core` project.
