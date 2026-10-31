# Plan type du rapport — Thème 2 : Navigation intelligente d'un robot

> Les figures `benchmark_*.png` et la capture se trouvent dans `docs/figures/`.
> Remplacez les chiffres d'exemple par ceux de **votre** benchmark (menu « Comparer les algorithmes »).

## 1. Introduction
- Contexte, objectif général, trois niveaux de difficulté, niveau visé (3).
- Hypothèses de modélisation : grille, 4 ou 8 directions, coût 1 / √2, interdiction de couper un coin.

## 2. Modélisation
- Grille = graphe non orienté pondéré ; sommets = cases libres ; arêtes = déplacements légaux.
- Environnement dynamique : patron *Observer* (`Environment.Listener`).
- Complexité mémoire : tableaux 1D, SearchArrays à génération (pas de réinitialisation).

## 3. Algorithmes (pour chacun : principe, pseudo-code, complexité, optimalité, justification)
| Niveau | Algorithme | Rôle dans le projet |
|---|---|---|
| 1 | BFS | chemin valide minimal en nombre de pas |
| 3 | Dijkstra | référence d'optimalité |
| 3 | A* (+ heuristiques Manhattan / Octile / Euclidienne / Chebyshev) | algorithme principal |
| 3 | A* pondéré, Greedy | compromis vitesse / qualité, contre-exemples |
| 3 | ARA* | **calcul sous contrainte de temps** : solution ε-optimale puis améliorée |
| 2-3 | D* Lite | **replanification incrémentale** quand un obstacle apparaît / disparaît |
| 3 | JPS | optimal avec très peu de cases développées (8 directions) |

Points à démontrer : admissibilité et cohérence des heuristiques (Manhattan surestime en 8 directions),
borne de sous-optimalité de A* pondéré (≤ w × optimal) et d'ARA* (≤ ε × optimal).

## 4. Architecture logicielle
- Paquets `model`, `algorithm`, `navigation`, `gui`, `benchmark`, `util` (voir `docs/uml/classes.puml`).
- Patrons : Strategy (`PathFinder`, `Heuristic`, `ReplanStrategy`), Observer, Template Method (`BestFirstSearch`).
- Optimisations : tas binaire indexé sans boxing, tableaux primitifs, voisins sans allocation.

## 5. Gestion de l'environnement dynamique (niveau 2)
- `Navigator.step()` : validation du chemin restant (`PathValidator`) ; replanification si le chemin est
  bloqué ou si un obstacle disparaît (un chemin plus court peut exister).
- Stratégie complète (relance de l'algorithme) vs incrémentale (D* Lite) : comparer le nombre de cases
  développées lors des replanifications (statistique « cumul » dans l'application).

## 6. Calcul borné dans le temps (niveau 3)
- `TimeBudget` : tous les algorithmes s'arrêtent à l'échéance et renvoient un chemin partiel
  (vers la case explorée la plus proche) ; ARA* renvoie sa meilleure solution ε-optimale.

## 7. Évaluation expérimentale
- Protocole : tailles, densités, nombre de cartes, échauffement du JIT, médiane de N mesures, graine fixe.
- Métriques : temps de calcul, longueur du chemin, cases explorées, écart à l'optimal.
- Résultats : tableaux et figures ; analyse (A* vs Dijkstra, JPS vs A*, coût de la replanification, effet de la densité).

## 8. Tests et validation
- 40 tests JUnit : contrat commun à tous les algorithmes, optimalité vs Dijkstra, budget de temps,
  heuristiques, replanification sous changements continus, cartes et environnement.

## 9. Limites et perspectives
- Cartes pondérées, robots à orientation, obstacles mobiles, Theta* (chemins any-angle), multi-robots.

## 10. Conclusion
