# 🤖 Ramasseur autonome de palets — Robot EV

> **Projet universitaire de robotique autonome (Université Grenoble Alpes — 2026-2027)  , L3 MIASHS ,  UE INTELLIGENCE ARTIFICIELLE**  
> **Encadrant :** Damien Pellier  
Professor of Computer Science at Université Grenoble Alpes
Laboratory of Computer Science of Grenoble (LIG) – UMR 5217
Head of the Marvin Research Team
> 
> **Équipe :** SOW Mohamed, GATEKA Aella Sania Stephy, FALL Mohamed, ISHIMWE Diela, KANAKIMANA Lys Leilla

---

## Présentation du projet

Ce projet consiste à concevoir le cerveau logiciel du robot mobile autonome **EV** (architecture *Tribot* LEGO MINDSTORMS EV3) capable de ramasser des palets dispersés sur un plateau de jeu (3 m x 2 m) et de les déposer dans une zone d'en-but matérialisée par une **ligne blanche**, en **totale autonomie** (aucune télécommande ni calcul externe pendant le match).

---

## Les documents du projet

Tous les livrables sont centralisés dans le dossier [`Rendu-final/`](Rendu-final/) du dépôt :

| N° | Document | Description | Accès direct |
| :--- | :--- | :--- | :--- |
| **1** | **Cahier des charges** | Besoins, spécifications fonctionnelles, contraintes du terrain et du matériel | [Ouvrir le dossier](Rendu-final/01-Cahier-des-charges) |
| **2** | **Rapport final** | Synthèse complète, analyse du règlement, stratégie d'inversion de trajet et bilan | [Ouvrir le dossier](Rendu-final/02-Rapport-final) |
| **3** | **Code** | Code source Java / leJOS EV3 et organisation du programme | [Ouvrir le dossier](Rendu-final/03-Code) |
| **4** | **Plan de test** | Scénarios de validation, essais capteurs/mouvements et critères de réussite | [Ouvrir le dossier](Rendu-final/04-Plan-de-test) |
| **5** | **Plan de développement** | Organisation de l'équipe, découpage des tâches et planning de réalisation | [Ouvrir le dossier](Rendu-final/05-Plan-de-Developpement) |
| **6** | **Document interne** | Architecture des classes Java / leJOS et explication technique du code | [Ouvrir le dossier](Rendu-final/06-Document-Interne) |

---

## Comment fonctionne EV ? (En bref)

EV agit seul grâce à trois capacités principales :
1. **Observer** son environnement avec ses capteurs (distance, toucher, couleur).
2. **Se repérer** dans l'espace en calculant sa position (x, y) et son orientation grâce aux rotations de ses roues.
3. **Décider** de ses actions en boucle jusqu'à ramasser jusqu'à **9 palets** en moins de **5 minutes**.

### Balayage

EV effectue un balayage frontal de 160° (de -80° à +80°) à l'aide de son capteur ultrasonore pour mesurer les distances et repérer les objets situés entre 33 cm et 50 cm (avec une calibration de tour complet à 825 unités d'encodeur), puis complète par un balayage fin de -40° à +40° autour du candidat approché pour affiner son orientation vers le centre du palet.

### Le cycle d'une mission en 6 étapes

**1. Balayage** ➔ **2. Approche** ➔ **3. Saisie** ➔ **4. Livraison** ➔ **5. Dépôt** ➔ **6. Retour inverse**

* **Balayage (Scan)** : EV tourne sur lui-même de -80° à +80° et utilise son capteur ultrasonore (comme un sonar) pour repérer les objets situés entre 33 cm et 50 cm.
* **Approche et centrage** : Il s'oriente vers l'objet le plus proche, s'en approche prudemment, puis effectue un mini-balayage fin pour viser exactement le centre du palet.
* **Saisie confirmée** : Il ouvre sa pince, avance et referme la pince dès que le capteur tactile touche le palet (le règlement interdit de simplement pousser les palets). Il recule ensuite de 3 cm pour ne pas bousculer les palets voisins.
* **Livraison vers l'en-but** : Il repère le mur latéral le plus proche, le longe, puis avance tout droit jusqu'à détecter la ligne blanche au sol grâce à son capteur de couleur.
* **Dépôt** : Arrivé sur la ligne blanche, il ouvre la pince, recule de 20 cm pour libérer le palet et enregistre cette zone comme « déjà livrée » pour ne pas reprendre le même palet.
* **Retour par le chemin inverse (l'astuce clé)** : Plutôt que de traverser le terrain en diagonale (au risque de rouler sur d'autres palets), EV rejoue exactement ses déplacements de livraison à l'envers pour revenir à son point de départ avec la même orientation.

---

## Équipement du robot EV (Matériel)

| Composant | Port | Rôle dans EV |
| :--- | :---: | :--- |
| **Roue gauche & Roue droite** | `A` et `C` | Déplacement et calcul de la distance parcourue (encodeurs) |
| **Pince motorisée** | `D` | Ouverture et fermeture du bras pour attraper les palets |
| **Capteur de couleur** | `S1` | Détection de la ligne blanche d'en-but au sol (code couleur `6`) |
| **Capteur tactile (bouton)** | `S2` | Confirmation physique que le palet est bien dans la pince |
| **Capteur ultrasonore (sonar)** | `S4` | Mesure de distance pour repérer les palets et éviter les murs (`15 cm`) |

---

## Architecture des classes Java

* **`Main`** : Initialise EV, attend trois secondes, lance la mission `ramasserTout()`, puis ferme proprement moteurs et capteurs.
* **`Robot`** : Coordonne la mission complète (scans, détection/sélection, déplacements, capture, livraison, retour inverse et gestion des erreurs/zones interdites).
* **`Mouvement`** : Encapsule les commandes des moteurs (`A`, `C`, `D`), les rotations (`ANGLE_TOUR_COMPLET = 825`), les déplacements mesurés par encodeurs et le bras.
* **`Capteur`** : Fournit les mesures ultrasonores (dont la lecture médiane), l'état du capteur tactile et l'identifiant de couleur.
* **`Position`** : Maintient les coordonnées `x` / `y` et le `cap` d'EV dans un repère local en mètres et degrés, ainsi que le recalage et la restauration de pose.
* **`DetectPalets`** : Regroupe les mesures du scan (entre `0,33 m` et `0,50 m`) et produit des candidats de palets ainsi que leur centre.
* **`Mesure`** : Stocke une paire angle-distance issue d'un échantillon de scan.

---

## Déploiement sur le robot EV

1. Disposer d'un environnement **Java 8** et de la bibliothèque / runtime **leJOS EV3**.
2. Compiler les classes situées dans `src/` avec les dépendances leJOS EV3.
3. Transférer le programme compilé sur le robot EV (via USB, Bluetooth ou Wi-Fi) et démarrer l'exécution locale autonome depuis la brique.

---

## Organisation du dépôt Git

* `README.md` : Page d'accueil et présentation du projet
* `Rendu-final/` : Les livrables du projet centralisés
* `src/` : Code source Java (leJOS EV3),Version f
  

---

## 🤖 Le robot EV

> **[S4 : Ultrason]** `(o)(o)` — Tête de détection  
> **[EV]** — Brique centrale autonome ═══ **[D : Pince]**  
> `(A)` **[Roue Gauche]** ———— `(C)` **[Roue Droite]**
