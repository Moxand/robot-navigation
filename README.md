# Navigation intelligente d'un robot dans un environnement dynamique

Projet de **Programmation Avancée** — Thème 2, niveau 3 (difficile) : un robot se déplace sur une grille
depuis un point de départ jusqu'à une destination en évitant des obstacles qui peuvent **apparaître ou
disparaître pendant le déplacement**. L'application affiche la grille, le robot, la destination, les obstacles
et le chemin calculé, et compare plusieurs algorithmes (temps de calcul, longueur du chemin, cases explorées).

![Capture de l'application](docs/figures/capture_application.png)

## Fonctionnalités

| Niveau | Fonctionnalité | Où |
|---|---|---|
| 1 | Chemin valide entre départ et destination, tracé en ligne continue | tous les algorithmes |
| 2 | Obstacles ajoutés / retirés pendant le déplacement (souris, aléatoire, « Bloquer le chemin »), replanification automatique | `Navigator`, `ObstacleGenerator` |
| 3 | Plus court chemin, calcul borné dans le temps, recalcul optimal à chaque changement, comparaison des méthodes | A\*, JPS, ARA\*, D\* Lite, `BenchmarkRunner` |

Algorithmes : **BFS, Dijkstra, Greedy Best-First, A\*, A\* pondéré, ARA\* (anytime), Jump Point Search, D\* Lite**,
avec 4 heuristiques (Octile, Manhattan, Euclidienne, Chebyshev), déplacements 4 ou 8 directions.

## Prérequis

- **JDK 17 ou plus récent** (21 recommandé)
- **Apache NetBeans 17+** (ou IntelliJ / Eclipse / VS Code) — Maven est intégré à NetBeans
- Aucune bibliothèque externe, hormis JUnit 5 pour les tests (téléchargé par Maven)

## Ouvrir et lancer avec Apache NetBeans

1. `Fichier › Ouvrir un projet…` puis choisir le dossier `robot-navigation` (l'icône Maven apparaît).
2. Clic droit sur le projet › `Propriétés › Sources` : vérifier *Source/Binary Format = 17* ou plus.
3. **Lancer** : touche `F6` (ou clic droit › *Run*). La fenêtre de l'application s'ouvre.
4. **Tests** : clic droit › *Test* (`Alt+F6`). 40 tests doivent passer.
5. **JAR exécutable** : clic droit › *Clean and Build* (`Maj+F11`), puis `java -jar target/robot-navigation-1.0.0.jar`.

En ligne de commande : `mvn package` puis `java -jar target/robot-navigation-1.0.0.jar`
(ou `scripts/run.sh`, `scripts/run.bat`).

## Utilisation

- **Souris** : clic gauche = poser/retirer des obstacles (glisser pour peindre), clic droit = gomme.
  Outils *Départ* / *Arrivée* pour déplacer les points.
- **Démarrer / Pause / Pas à pas / Réinitialiser** ; curseur de vitesse.
- **Aperçu automatique** : le chemin se met à jour pendant que vous dessinez, avant même de démarrer.
- **Obstacles dynamiques automatiques** + fréquence réglable, ou **Bloquer le chemin devant le robot**
  pour forcer une replanification à la demande.
- **Budget de calcul (ms)** : limite le temps de chaque recherche. Les algorithmes renvoient alors un chemin partiel,
  et ARA\* renvoie sa meilleure solution ε-optimale. `0` = illimité.
- **Cartes prédéfinies** : couloir, labyrinthe, pièces, *impasse* (piège classique pour Greedy), terrain dense.
- **Comparer les algorithmes** : benchmark avec tableau, 3 graphiques, export CSV et PNG.

Légende : jaune = chemin prévu, vert = trace parcourue, bleu translucide = cases explorées par le dernier calcul
(plus foncé = développée plusieurs fois, par exemple avec ARA\*).

## Benchmark en console

```
java -jar target/robot-navigation-1.0.0.jar --benchmark     # ou scripts/benchmark.sh | .bat
```
Écrit `data/results/benchmark.csv` (séparateur `;`, virgule décimale : s'ouvre directement dans Excel).
Un exemple de résultats et de graphiques figure dans `data/results/` et `docs/figures/`.

## Structure du projet

```
src/main/java/com/robotnav/
├── Main.java                  point d'entrée (GUI, ou --benchmark)
├── model/                     Grid, Position, Movement, Robot, Environment (+ Listener)
├── algorithm/                 PathFinder, BestFirstSearch, PathResult, TimeBudget, PathFinderFactory
│   ├── basic/                 BFS, Dijkstra, Greedy
│   ├── astar/                 A*, A* pondéré, ARA*
│   ├── jps/                   Jump Point Search
│   ├── incremental/           D* Lite
│   ├── heuristic/             Octile, Manhattan, Euclidienne, Chebyshev
│   └── structure/             BinaryHeap indexé, SearchArrays, IntList
├── navigation/                Navigator, PathValidator, ReplanStrategy (complète / incrémentale), ObstacleGenerator
├── gui/                       MainFrame, GridPanel, ControlPanel, StatsPanel, SimulationController, BenchmarkDialog…
├── benchmark/                 BenchmarkRunner, ScenarioFactory, ChartBuilder, ResultExporter, ConsoleBenchmark
└── util/                      MapIO, MazeGenerator, Stopwatch, Config
src/main/resources/maps/       cartes prédéfinies (.map)
src/test/java/…                40 tests JUnit 5
docs/                          uml/classes.puml, rapport/PLAN_RAPPORT.md, figures/
```

## Publier sur GitHub

```
cd robot-navigation
git init
git add .
git commit -m "Navigation de robot : A*, JPS, ARA*, D* Lite + interface Swing"
git branch -M main
git remote add origin https://github.com/<votre-compte>/robot-navigation.git
git push -u origin main
```
Le fichier `.github/workflows/build.yml` compile et teste automatiquement à chaque *push*.
Travail en binôme : une branche par fonctionnalité (`git switch -c feature/gui`), puis *Pull Request*.

## Détails d'implémentation à connaître pour la soutenance

- **Diagonales** : coût √2, interdites si elles « coupent un coin » d'obstacle (les deux cases orthogonales doivent être libres).
- **A\*** : file à priorité = tas binaire indexé sans boxing ; départage à égalité de f par le plus petit h.
- **ARA\*** : ε initial réglable, diminué de 0,5 à chaque itération ; solution ε-optimale à tout instant.
- **D\* Lite** : recherche inversée avec valeurs g/rhs conservées ; comparaison des clés avec une tolérance de 1e-9
  (les sommes de 1 et de √2 ne sont pas exactes en flottant : sans cela, des cases périmées restaient non traitées).
- **JPS** : version « sans coupe-coin » ; en 4 directions il n'est pas applicable et délègue à A\*.
- **Réplanification** : sur obstacle apparu *sur le chemin* ou obstacle *disparu* (un trajet plus court peut exister).
- **Thread graphique** : la simulation tourne sur l'EDT, mais chaque recherche est bornée par le budget de temps ;
  le benchmark, lui, tourne dans un `SwingWorker`.

## Dépannage

- *« invalid target release: 17 »* : NetBeans utilise un JDK plus ancien → `Outils › Java Platforms` puis choisir un JDK 17+.
- *Fenêtre vide ou texte tronqué* : agrandir la fenêtre (minimum 1180 × 720).
- *Tests non détectés* : vérifier que le projet est bien un projet Maven et que JUnit a pu être téléchargé (connexion internet au premier build).
