========================================================================
          PROJET PAA - AFFECTATION DE CHAMBRES POUR UN VOYAGE
========================================================================

Membres du groupe :
  - Léonard SZOKE (N° étudiant : [à compléter])
  - Julian BRUNELLA (N° étudiant : 22403298)


========================================================================
1. PRESENTATION DU PROJET
========================================================================

Ce projet résout un problème d'affectation de chambres pour un groupe de
participants à un voyage. Chaque personne dispose d'une liste ordonnée
de préférences sur l'ensemble des chambres, et certaines paires de
personnes ne s'aiment pas (relations de conflit modélisées par un graphe
non orienté).

Une personne est dite "jalouse" si au moins un de ses voisins de conflit
obtient une chambre qu'elle préfère à la sienne. L'objectif est de
trouver une affectation valide minimisant le coût total, c'est-à-dire le
nombre de personnes jalouses.

Le programme gère deux modes de fonctionnement :
  - Mode manuel (Partie 1, sans argument) : saisie interactive du groupe,
    des conflits, des préférences et échanges manuels de chambres.
  - Mode fichier (Partie 2, avec un fichier en argument) : chargement et
    validation stricte d'un fichier texte, affichage de l'affectation,
    résolution automatique optimisée et sauvegarde de la solution.


========================================================================
2. ARBORESCENCE DU PROJET
========================================================================

.
├── README.txt
├── doc/                                      (Documentation Javadoc)
├── tests/                                    (Fichiers de test)
└── src/
    └── main/
        └── java/
            └── voyage/
                ├── Main.java                         (Point d'entrée du programme)
                ├── exception/
                │   ├── FormatFichierException.java   (Erreurs de syntaxe/cohérence fichier)
                │   └── SaisieInvalideException.java  (Erreurs de saisie utilisateur)
                ├── io/
                │   ├── EcriveurFichier.java          (Sauvegarde de l'affectation)
                │   └── LecteurFichier.java           (Lecture et validation du fichier)
                ├── model/
                │   ├── Affectation.java              (Attribution des chambres et coût)
                │   ├── Groupe.java                   (Participants, chambres et conflits)
                │   └── Personne.java                 (Participant et préférences)
                ├── solver/
                │   ├── Solveur.java                  (Interface commune des solveurs)
                │   ├── SolveurNaif.java              (Algorithme glouton - Partie 1)
                │   ├── SolveurApproximatif.java      (Algorithme approximatif - Partie 2)
                │   └── SolveurOptimise.java          (Solveur hybride optimisé)
                └── ui/
                    └── InterfaceTextuelle.java       (Menus et interactions terminal)


========================================================================
3. COMPILATION ET EXECUTION
========================================================================

Toutes les commandes ci-dessous s'exécutent depuis la racine du projet
(le dossier contenant README.txt et src/) :

1) Compilation :
   javac -d bin src/main/java/voyage/*.java src/main/java/voyage/exception/*.java src/main/java/voyage/io/*.java src/main/java/voyage/model/*.java src/main/java/voyage/solver/*.java src/main/java/voyage/ui/*.java

2) Exécution en mode manuel (Partie 1 - sans argument) :
   java -cp bin main.java.voyage.Main

3) Exécution en mode fichier (Partie 2 - avec un fichier en argument) :
   java -cp bin main.java.voyage.Main tests/fichier.txt


========================================================================
4. FORMAT DES FICHIERS ET GESTION DES ERREURS
========================================================================

Format attendu en entrée (ordre strict obligatoire) :
  1. Déclaration des personnes :   personne(Nom).
  2. Déclaration des chambres :    chambre(NomChambre).
  3. Relations de conflit :        deteste(Pers1, Pers2).   (optionnel)
  4. Préférences complètes :       preferences(Pers, Ch1, Ch2, ...).

Les noms doivent être strictement alphanumériques ([a-zA-Z0-9]+).
LecteurFichier vérifie la ponctuation, l'ordre des sections, l'unicité
des noms, l'égalité entre le nombre de personnes et de chambres, ainsi
que la complétude des préférences. En cas d'erreur, un message précis
indiquant le numéro de ligne est affiché et le programme s'arrête
proprement.

Format produit en sortie (option 3 du menu) :
  affectation(NomPersonne, NomChambre).

EcriveurFichier empêche l'écrasement du fichier d'entrée (comparaison
via getCanonicalFile()), ainsi que les chemins vides ou pointant vers
un dossier.


========================================================================
5. ALGORITHMES DE RESOLUTION
========================================================================

Trois implémentations de l'interface Solveur sont présentes :

1) SolveurNaif (glouton) :
   Attribue à chaque personne sa chambre préférée parmi celles encore
   disponibles. Rapide, utilisé pour initialiser l'affectation au
   démarrage.

2) SolveurApproximatif (Algorithme 1 du sujet) :
   Part de la solution naïve et effectue k tentatives d'échanges entre
   deux personnes en conflit choisies aléatoirement, en ne conservant
   que les échanges qui réduisent strictement le coût.

3) SolveurOptimise (utilisé par l'option "résolution automatique") :
   Pour accélérer les calculs, le groupe est converti en tableaux
   primitifs (int[]) et chaque échange est évalué par delta-évaluation
   (seules les deux personnes échangées et leurs voisins de conflit sont
   réévalués). Le solveur adapte ensuite sa stratégie à la taille n du
   groupe :
     - n <= 8 : recherche exacte par Branch and Bound (personnes triées
       par degré de conflit décroissant, élagage dès que le nombre de
       jaloux certains atteint le meilleur coût connu). Garantit le coût
       minimal absolu en quelques millisecondes.
     - 9 <= n <= 50 : Recuit Simulé multi-start (5 départs, échanges
       ciblés à 70 % sur les personnes jalouses, acceptation des coups
       neutres et règle de Metropolis exp(-delta / T)), suivi d'une
       descente locale exhaustive 2-opt pour garantir un minimum local.
     - n > 50 : Recuit Simulé multi-start uniquement (sans l'étape
       2-opt), avec un budget d'itérations plafonné afin de conserver un
       temps d'exécution rapide et borné.


========================================================================
6. SOURCES ET REFERENCES
========================================================================

1. ALGORITHME GLOUTON (SolveurNaif / initialisation de SolveurOptimise)
------------------------------------------------------------------------
Source :
  Contributeurs de Wikipédia. « Algorithme glouton ». Wikipédia,
  l'encyclopédie libre.
  URL : https://fr.wikipedia.org/wiki/Algorithme_glouton

Principe présenté :
  Heuristique constructive gloutonne.

Apport pour le projet :
  Permet de comprendre l'intérêt et les limites d'un choix local à
  chaque étape sans retour en arrière. L'algorithme est très rapide
  mais ne garantit pas l'optimum global : il est donc utilisé ici pour
  produire une première solution valide et un premier coût de référence
  avant de lancer une méthode plus poussée.


2. SEPARATION ET EVALUATION / BRANCH AND BOUND (n <= 8)
------------------------------------------------------------------------
Source :
  Contributeurs de Wikipédia. « Séparation et évaluation ». Wikipédia,
  l'encyclopédie libre.
  URL : https://fr.wikipedia.org/wiki/S%C3%A9paration_et_%C3%A9valuation

Principe présenté :
  Recherche exacte par arbre de décision avec élagage (Branch and Bound).

Apport pour le projet :
  Explique comment explorer les solutions possibles en coupant
  immédiatement les branches qui ne peuvent plus améliorer la meilleure
  solution déjà trouvée (élagage). Comme la complexité reste
  exponentielle dans le pire cas, cette méthode est réservée aux petits
  groupes (n <= 8) afin de garantir le coût minimal absolu en quelques
  millisecondes.


3. RECUIT SIMULE (n > 8)
------------------------------------------------------------------------
Sources :
  - Rossmanith, Peter. « Le recuit simulé ». Interstices.info (Inria),
    26 mars 2009.
    URL : https://interstices.info/le-recuit-simule/

  - Contributeurs de Wikipédia. « Recuit simulé ». Wikipédia,
    l'encyclopédie libre.
    URL : https://fr.wikipedia.org/wiki/Recuit_simul%C3%A9
    (Référence originale citée : Kirkpatrick, S., Gelatt, C. D. Jr., &
    Vecchi, M. P., « Optimization by Simulated Annealing », Science,
    vol. 220, n° 4598, 1983, p. 671-680.)

Principe présenté :
  Métaheuristique du recuit simulé, règle d'acceptation de Metropolis
  et diminution progressive de la température.

Apport pour le projet :
  L'article d'Interstices présente l'analogie avec la métallurgie et
  l'intérêt d'accepter temporairement des solutions moins bonnes pour
  sortir des minimums locaux. La page Wikipédia fournit les formules
  concrètes implémentées : probabilité d'acceptation exp(-delta / T)
  pour une dégradation delta > 0 et décroissance géométrique de la
  température T.


4. RECHERCHE LOCALE ET ALGORITHME 2-OPT (9 <= n <= 50)
------------------------------------------------------------------------
Sources :
  - Contributeurs de Wikipédia. « Recherche locale (optimisation) ».
    Wikipédia, l'encyclopédie libre.
    URL : https://fr.wikipedia.org/wiki/Recherche_locale_(optimisation)

  - Contributeurs de Wikipédia. « 2-opt ». Wikipédia, l'encyclopédie
    libre.
    URL : https://fr.wikipedia.org/wiki/2-opt

Principe présenté :
  Amélioration itérative par exploration du voisinage (échanges de
  paires).

Apport pour le projet :
  Montre comment améliorer une solution en testant des échanges simples
  entre deux éléments tant que le coût diminue, mais aussi pourquoi
  cette méthode seule reste bloquée dans des minimums locaux. Elle est
  donc utilisée en fin de résolution (après le recuit simulé) pour
  garantir qu'aucun échange simple améliorant n'a été oublié sur les
  groupes de taille moyenne.


5. DELTA-EVALUATION (calculerDeltaEchange)
------------------------------------------------------------------------
Source :
  Özcan, Ender. « Introduction to Optimisation using Metaheuristics »
  (supports de cours). UKACM, 2022.
  URL : https://ukacm.org/wp-content/uploads/2023/01/metaheuristics-UKACM2022_E_Ozcan.pdf

Principe présenté :
  Évaluation incrémentale (delta-évaluation) de la fonction objectif.

Apport pour le projet :
  Au lieu de recalculer le coût sur l'ensemble du groupe à chaque
  échange testé, on calcule uniquement la variation de coût (delta) sur
  les personnes réellement impactées (les deux personnes échangées et
  leurs voisins de conflit). Cette optimisation permet d'évaluer des
  dizaines de milliers d'échanges en quelques millisecondes.


6. MELANGE DE FISHER-YATES (départs aléatoires / multi-start)
------------------------------------------------------------------------
Source :
  Contributeurs de Wikipédia. « Mélange de Fisher-Yates ». Wikipédia,
  l'encyclopédie libre.
  URL : https://fr.wikipedia.org/wiki/M%C3%A9lange_de_Fisher-Yates

Principe présenté :
  Génération uniforme d'une permutation aléatoire en place en O(n).

Apport pour le projet :
  Utilisé pour générer les différentes affectations initiales lors des
  redémarrages (multi-start) du recuit simulé, afin d'explorer
  différentes zones de l'espace de recherche sans biais statistique.