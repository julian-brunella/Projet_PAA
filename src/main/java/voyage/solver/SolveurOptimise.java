package main.java.voyage.solver;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Implémentation du solveur optimisé pour le problème d'affectation des chambres.
 * Il adapte sa méthode de résolution en fonction de la taille du groupe :
 * <ul>
 *   <li>Petits groupes (jusqu'à 8 personnes) : recherche exacte (Branch and Bound) pour trouver le meilleur coût possible.</li>
 *   <li>Groupes moyens (de 9 à 50 personnes) : recuit simulé avec plusieurs départs, complété par l'algorithme 2-opt.</li>
 *   <li>Grands groupes (plus de 50 personnes) : recuit simulé uniquement (sans l'algo 2-opt), avec un nombre d'itérations plafonné pour garder un temps de calcul rapide.</li>
 * </ul>
 * <p>
 * Liste des méthodes :
 * <ul>
 *   <li>solve : résout le problème d'affectation avec la stratégie la plus adaptée à la taille du groupe.</li>
 * </ul>
 */
public class SolveurOptimise implements Solveur {
    private static final int SEUIL_EXACT = 8; // taille maximale pour lancer la recherche exacte
    private static final int SEUIL_POLISSAGE = 50; // taille maximale pour appliquer la descente locale 2-opt à la fin
    private static final int NB_REDEMARRAGES = 5; // nombre de points de départ testés dans le recuit simulé
    private static final double TEMP_INITIALE = 2.5; // température de départ du recuit simulé
    private static final double TEMP_FINALE = 0.01; // température minimale en fin de recuit
    private final Random random; // générateur aléatoire pour les tirages du recuit simulé

    /**
     * Constructeur de SolveurOptimise.
     * Initialise le générateur aléatoire utilisé pendant la recherche.
     */
    public SolveurOptimise() {
        this.random = new Random();
    }

    /**
     * Résout le problème d'attribution des chambres en choisissant la stratégie adaptée au nombre de participants.
     *
     * @param groupe L'instance du groupe de personnes dans le problème.
     * @return La meilleure affectation trouvée par le solveur.
     */
    @Override
    public Affectation solve(Groupe groupe) {
        List<Personne> personnes = groupe.getPersonnes();
        int n = personnes.size();

        // Cas trivial : avec 0 ou 1 personne, il n'y a aucune jalousie possible
        if (n <= 1) {
            return new SolveurNaif().solve(groupe);
        }

        // On prépare une représentation du groupe en tableaux d'entiers pour faire les calculs beaucoup plus vite
        ContexteResolution ctx = new ContexteResolution(groupe, personnes, this.random);

        // On commence par une solution gloutonne rapide pour avoir un premier coût de référence
        ctx.initialiserGlouton();
        if (ctx.meilleurCout == 0) {
            // Si le coût est déjà à 0, on ne peut pas faire mieux : on s'arrête tout de suite
            return ctx.construireAffectation(groupe);
        }

        // On choisit l'algorithme selon la taille du groupe
        if (n <= SEUIL_EXACT) {
            ctx.resoudreExact();
        } else {
            ctx.resoudreRecuitSimule();
            // Pour les groupes moyens, on fait une dernière passe locale pour éliminer les derniers échanges simples possibles
            if (n <= SEUIL_POLISSAGE && ctx.meilleurCout > 0) {
                ctx.polissageLocal();
            }
        }

        // On reconvertit le résultat interne en un véritable objet Affectation
        return ctx.construireAffectation(groupe);
    }

    /**
     * Classe interne qui représente le groupe sous forme de tableaux d'entiers (int[]).
     * C'est une optimisation pour tester des milliers d'échanges très rapidement,
     * sans passer par des Map ni recréer des objets Affectation à chaque tour de boucle.
     * <p>
     * Liste des méthodes principales :
     * <ul>
     *   <li>initialiserGlouton : calcule une première affectation rapide (même logique que SolveurNaif).</li>
     *   <li>resoudreExact : lance la recherche exacte par Branch and Bound pour les petits groupes.</li>
     *   <li>resoudreRecuitSimule : lance le recuit simulé avec plusieurs départs.</li>
     *   <li>polissageLocal : teste toutes les paires possibles pour améliorer une dernière fois la solution.</li>
     *   <li>calculerDeltaEchange : calcule uniquement la variation de coût provoquée par un échange.</li>
     *   <li>construireAffectation : transforme la meilleure solution interne en objet Affectation.</li>
     * </ul>
     */
    private static class ContexteResolution {
        private final int n; // nombre de personnes (et donc de chambres)
        private final List<Personne> personnes; // correspondance indice -> Personne
        private final List<String> chambres; // correspondance indice -> nom de chambre
        private final Random random;

        // rangs[p][c] donne le rang de la chambre c pour la personne p (0 = chambre préférée)
        private final int[][] rangs;
        // preferencesOrdonnees[p][k] donne l'indice de la k-ième chambre préférée de la personne p
        private final int[][] preferencesOrdonnees;
        // voisins[p] contient les indices des personnes en conflit avec p
        private final int[][] voisins;

        // Meilleure solution retenue depuis le début de la résolution
        private final int[] meilleureAffectation;
        private int meilleurCout;

        // Tableaux réutilisés à chaque échange pour la delta-évaluation, afin d'éviter de réallouer de la mémoire en boucle
        private final int[] marqueur;
        private final int[] impactes;
        private final boolean[] nouveauJalouse;
        private int versionMarqueur; // compteur incrémenté à chaque échange pour éviter de remettre le tableau marqueur à 0
        private int nbImpactes;

        /**
         * Constructeur de ContexteResolution.
         * Convertit les objets Personne, leurs préférences et leurs conflits en tableaux d'indices.
         *
         * @param groupe    Le groupe à résoudre.
         * @param personnes La liste ordonnée des personnes du groupe.
         * @param random    Le générateur aléatoire à utiliser.
         */
        ContexteResolution(Groupe groupe, List<Personne> personnes, Random random) {
            this.personnes = personnes;
            this.n = personnes.size();
            this.chambres = new ArrayList<>(groupe.getChambres());
            this.random = random;

            // On associe un indice de 0 à n-1 à chaque chambre et à chaque personne
            Map<String, Integer> indexChambre = new HashMap<>();
            for (int i = 0; i < n; i++) {
                indexChambre.put(chambres.get(i), i);
            }

            Map<Personne, Integer> indexPersonne = new HashMap<>();
            for (int i = 0; i < n; i++) {
                indexPersonne.put(personnes.get(i), i);
            }

            this.rangs = new int[n][n];
            this.preferencesOrdonnees = new int[n][n];
            this.voisins = new int[n][];

            // On remplit la matrice des rangs et la liste d'adjacence des conflits pour chaque personne
            for (int p = 0; p < n; p++) {
                Personne pers = personnes.get(p);
                List<String> prefs = pers.getPreferences();
                for (int r = 0; r < n; r++) {
                    int c = indexChambre.get(prefs.get(r));
                    rangs[p][c] = r;
                    preferencesOrdonnees[p][r] = c;
                }

                Set<Personne> voisinsSet = groupe.getVoisinsConflit(pers);
                voisins[p] = new int[voisinsSet.size()];
                int k = 0;
                for (Personne v : voisinsSet) {
                    voisins[p][k++] = indexPersonne.get(v);
                }
            }

            this.meilleureAffectation = new int[n];
            this.meilleurCout = n + 1; // valeur volontairement plus grande que le maximum possible (n)
            this.marqueur = new int[n];
            this.impactes = new int[n];
            this.nouveauJalouse = new boolean[n];
            this.versionMarqueur = 0;
        }

        /**
         * Construit une première affectation gloutonne (même principe que SolveurNaif).
         * Chaque personne reçoit sa chambre préférée parmi celles encore libres.
         */
        void initialiserGlouton() {
            int[] affectation = new int[n];
            boolean[] chambrePrise = new boolean[n];

            for (int p = 0; p < n; p++) {
                for (int r = 0; r < n; r++) {
                    int c = preferencesOrdonnees[p][r];
                    if (!chambrePrise[c]) {
                        affectation[p] = c;
                        chambrePrise[c] = true;
                        break;
                    }
                }
            }

            // On enregistre cette première solution si elle améliore le meilleur coût actuel
            int cout = calculerCoutComplet(affectation);
            if (cout < meilleurCout) {
                meilleurCout = cout;
                System.arraycopy(affectation, 0, meilleureAffectation, 0, n);
            }
        }

        /**
         * Prépare et lance la recherche exacte par Branch and Bound pour les petits groupes.
         * On trie les personnes par nombre de conflits décroissant : placer d'abord les plus "problématiques" permet de détecter les jaloux plus tôt et de couper les mauvaises branches plus rapidement.
         */
        void resoudreExact() {
            Integer[] ordreTmp = new Integer[n];
            for (int i = 0; i < n; i++) {
                ordreTmp[i] = i;
            }
            Arrays.sort(ordreTmp, (a, b) -> Integer.compare(voisins[b].length, voisins[a].length));

            int[] ordrePersonnes = new int[n];
            for (int i = 0; i < n; i++) {
                ordrePersonnes[i] = ordreTmp[i];
            }

            int[] affectationPartielle = new int[n];
            Arrays.fill(affectationPartielle, -1); // -1 signifie que la personne n'a pas encore de chambre
            boolean[] chambreUtilisee = new boolean[n];
            boolean[] dejaJalouse = new boolean[n];
            int[][] nouveauxJaloux = new int[n][n]; // mémorise qui devient jaloux à chaque profondeur pour annuler proprement au retour

            explorerBranchAndBound(0, 0, ordrePersonnes, affectationPartielle, chambreUtilisee, dejaJalouse, nouveauxJaloux);
        }

        /**
         * Méthode de recherche exacte (retour sur trace avec élagage).
         * Elle attribue une chambre à la personne courante, met à jour les personnes devenues jalouses, et arrête d'explorer la branche dès qu'elle ne peut plus battre meilleurCout.
         *
         * @param profondeur           L'indice de la personne à placer dans ordrePersonnes.
         * @param jalouxCertains       Le nombre de personnes déjà assurément jalouses dans l'affectation partielle.
         * @param ordrePersonnes       L'ordre dans lequel on place les personnes.
         * @param affectationPartielle Le tableau des chambres déjà attribuées (-1 si non attribuée).
         * @param chambreUtilisee      Indique quelles chambres sont déjà occupées.
         * @param dejaJalouse          Indique quelles personnes sont déjà comptées comme jalouses.
         * @param nouveauxJaloux       Tableau de travail mémorisant les nouveaux jaloux ajoutés à chaque étape.
         */
        private void explorerBranchAndBound(int profondeur, int jalouxCertains, int[] ordrePersonnes, int[] affectationPartielle, boolean[] chambreUtilisee, boolean[] dejaJalouse, int[][] nouveauxJaloux) {
            // Si on a déjà trouvé une solution sans aucun jaloux, inutile de continuer
            if (meilleurCout == 0) {
                return;
            }

            // Cas de base : toutes les personnes ont reçu une chambre
            if (profondeur == n) {
                if (jalouxCertains < meilleurCout) {
                    meilleurCout = jalouxCertains;
                    System.arraycopy(affectationPartielle, 0, meilleureAffectation, 0, n);
                }
                return;
            }

            int p = ordrePersonnes[profondeur];
            int[] prefsP = preferencesOrdonnees[p];
            int[] voisinsP = voisins[p];
            int[] marquesIci = nouveauxJaloux[profondeur];

            // On teste les chambres disponibles dans l'ordre des préférences de p (meilleures chances d'éviter la jalousie tôt)
            for (int idx = 0; idx < n; idx++) {
                int c = prefsP[idx];
                if (chambreUtilisee[c]) {
                    continue;
                }

                // On essaie d'attribuer la chambre c à la personne p
                affectationPartielle[p] = c;
                chambreUtilisee[c] = true;

                int nbMarques = 0;
                int rangPC = rangs[p][c];

                // On vérifie d'abord si p est jalouse d'un voisin déjà placé
                for (int v : voisinsP) {
                    int chambreV = affectationPartielle[v];
                    if (chambreV != -1 && rangs[p][chambreV] < rangPC) {
                        dejaJalouse[p] = true;
                        marquesIci[nbMarques++] = p;
                        break; // une personne jalouse ne compte que pour 1
                    }
                }

                // On vérifie ensuite si un voisin déjà placé (et pas encore jaloux) devient jaloux de la chambre de p
                for (int v : voisinsP) {
                    int chambreV = affectationPartielle[v];
                    if (chambreV != -1 && !dejaJalouse[v] && rangs[v][c] < rangs[v][chambreV]) {
                        dejaJalouse[v] = true;
                        marquesIci[nbMarques++] = v;
                    }
                }

                int nouveauCoutCertains = jalouxCertains + nbMarques;

                // On n'explore la suite que si on a encore une chance de faire strictement mieux que meilleurCout (élagage)
                if (nouveauCoutCertains < meilleurCout) {
                    explorerBranchAndBound(profondeur + 1, nouveauCoutCertains, ordrePersonnes,
                            affectationPartielle, chambreUtilisee, dejaJalouse, nouveauxJaloux);
                }

                // On annule exactement ce qui a été modifié à cette étape (retour sur trace)
                for (int i = 0; i < nbMarques; i++) {
                    dejaJalouse[marquesIci[i]] = false;
                }
                affectationPartielle[p] = -1;
                chambreUtilisee[c] = false;

                if (meilleurCout == 0) {
                    return;
                }
            }
        }

        /**
         * Recherche une bonne affectation par recuit simulé avec plusieurs points de départ.
         * À chaque étape, on accepte toujours les échanges qui améliorent ou maintiennent le coût, et parfois un échange légèrement moins bon selon la température pour sortir des minimums locaux.
         */
        void resoudreRecuitSimule() {
            // Nombre d'itérations adapté à la taille du groupe, mais plafonné pour rester rapide sur les gros fichiers
            int nbIterations = Math.min(30000, Math.max(5000, n * n * 30));
            // Coefficient par lequel on multiplie la température à chaque tour pour passer de TEMP_INITIALE à TEMP_FINALE
            double alpha = Math.pow(TEMP_FINALE / TEMP_INITIALE, 1.0 / nbIterations);

            int[] affectation = new int[n];
            boolean[] estJalouse = new boolean[n];

            for (int essai = 0; essai < NB_REDEMARRAGES && meilleurCout > 0; essai++) {
                if (essai == 0) {
                    // Pour le premier essai, on part de la solution gloutonne déjà calculée
                    System.arraycopy(meilleureAffectation, 0, affectation, 0, n);
                } else {
                    // Pour les essais suivants, on repart d'une affectation aléatoire pour explorer une autre zone
                    genererPermutationAleatoire(affectation);
                }

                int coutCourant = initialiserStatutsJalousie(affectation, estJalouse);
                if (coutCourant < meilleurCout) {
                    meilleurCout = coutCourant;
                    System.arraycopy(affectation, 0, meilleureAffectation, 0, n);
                    if (meilleurCout == 0) {
                        return;
                    }
                }

                double temperature = TEMP_INITIALE;

                for (int iter = 0; iter < nbIterations && meilleurCout > 0; iter++) {
                    int p1;
                    int p2;

                    // 70 % du temps on cible directement une personne jalouse pour essayer de débloquer sa situation ;
                    // 30 % du temps on choisit librement deux personnes quelconques pour garder de la diversité
                    if (coutCourant > 0 && random.nextDouble() < 0.7) {
                        p1 = choisirPersonneJalouse(estJalouse, coutCourant);
                        if (voisins[p1].length > 0 && random.nextBoolean()) {
                            p2 = voisins[p1][random.nextInt(voisins[p1].length)];
                        } else {
                            p2 = choisirAutrePersonne(p1);
                        }
                    } else {
                        p1 = random.nextInt(n);
                        p2 = choisirAutrePersonne(p1);
                    }

                    // On calcule la variation de coût (delta) provoquée par cet échange
                    int delta = calculerDeltaEchange(p1, p2, affectation, estJalouse);

                    // On garde l'échange s'il améliore/maintient le score, ou avec une probabilité exp(-delta / T) s'il le dégrade
                    if (delta <= 0 || random.nextDouble() < Math.exp(-delta / temperature)) {
                        confirmerEchange(estJalouse);
                        coutCourant += delta;

                        if (coutCourant < meilleurCout) {
                            meilleurCout = coutCourant;
                            System.arraycopy(affectation, 0, meilleureAffectation, 0, n);
                        }
                    } else {
                        // Échange refusé, on remet les chambres comme avant
                        annulerEchange(p1, p2, affectation);
                    }

                    // On diminue progressivement la température
                    temperature *= alpha;
                }
            }
        }

        /**
         * Algorithme 2-opt sur la meilleure solution trouvée.
         * On teste systématiquement toutes les paires de personnes tant qu'un échange permet de réduire le coût.
         */
        void polissageLocal() {
            int[] affectation = Arrays.copyOf(meilleureAffectation, n);
            boolean[] estJalouse = new boolean[n];
            int coutCourant = initialiserStatutsJalousie(affectation, estJalouse);

            boolean ameliore = true;
            while (ameliore && coutCourant > 0) {
                ameliore = false;
                for (int i = 0; i < n - 1 && coutCourant > 0; i++) {
                    for (int j = i + 1; j < n && coutCourant > 0; j++) {
                        int delta = calculerDeltaEchange(i, j, affectation, estJalouse);
                        if (delta < 0) {
                            // On applique immédiatement tout échange qui fait baisser le nombre de jaloux
                            confirmerEchange(estJalouse);
                            coutCourant += delta;
                            ameliore = true;
                        } else {
                            annulerEchange(i, j, affectation);
                        }
                    }
                }
            }

            if (coutCourant < meilleurCout) {
                meilleurCout = coutCourant;
                System.arraycopy(affectation, 0, meilleureAffectation, 0, n);
            }
        }

        /**
         * Échange les chambres de p1 et p2 directement dans le tableau et calcule la différence de coût (delta).
         * Pour éviter de recalculer tout le groupe, on ne revérifie que p1, p2 et leurs voisins de conflit, car ce sont les seules personnes dont le statut de jalousie peut changer.
         *
         * @param p1          L'indice de la première personne.
         * @param p2          L'indice de la seconde personne.
         * @param affectation Le tableau d'affectation courant (modifié sur place).
         * @param estJalouse  Le tableau indiquant qui était jaloux avant l'échange.
         * @return La variation de coût (négative si l'échange améliore la solution, positive s'il la dégrade).
         */
        private int calculerDeltaEchange(int p1, int p2, int[] affectation, boolean[] estJalouse) {
            // On change de numéro de version pour repartir d'un marquage propre sans réinitialiser tout le tableau
            versionMarqueur++;
            if (versionMarqueur == Integer.MAX_VALUE) {
                Arrays.fill(marqueur, 0);
                versionMarqueur = 1;
            }

            // On rassemble sans doublon toutes les personnes potentiellement impactées par l'échange
            nbImpactes = 0;
            ajouterImpacte(p1);
            ajouterImpacte(p2);
            for (int v : voisins[p1]) {
                ajouterImpacte(v);
            }
            for (int v : voisins[p2]) {
                ajouterImpacte(v);
            }

            // On réalise l'échange sur place dans le tableau
            int tmp = affectation[p1];
            affectation[p1] = affectation[p2];
            affectation[p2] = tmp;

            // On compare l'ancien et le nouveau statut de jalousie uniquement pour les personnes impactées
            int delta = 0;
            for (int i = 0; i < nbImpactes; i++) {
                int u = impactes[i];
                boolean apres = verifierJalouse(u, affectation);
                nouveauJalouse[i] = apres;
                if (apres && !estJalouse[u]) {
                    delta++; // u est devenue jalouse
                } else if (!apres && estJalouse[u]) {
                    delta--; // u n'est plus jalouse
                }
            }
            return delta;
        }

        /**
         * Ajoute une personne à la liste des personnes à revérifier lors de l'échange en cours, uniquement si elle n'y figure pas déjà.
         *
         * @param u L'indice de la personne potentiellement impactée.
         */
        private void ajouterImpacte(int u) {
            if (marqueur[u] != versionMarqueur) {
                marqueur[u] = versionMarqueur;
                impactes[nbImpactes++] = u;
            }
        }

        /**
         * Valide les nouveaux statuts de jalousie calculés lorsque l'échange est accepté.
         *
         * @param estJalouse Le tableau des statuts de jalousie à mettre à jour.
         */
        private void confirmerEchange(boolean[] estJalouse) {
            for (int i = 0; i < nbImpactes; i++) {
                estJalouse[impactes[i]] = nouveauJalouse[i];
            }
        }

        /**
         * Annule un échange refusé en remettant les chambres de p1 et p2 à leur position précédente.
         *
         * @param p1          L'indice de la première personne.
         * @param p2          L'indice de la seconde personne.
         * @param affectation Le tableau d'affectation à restaurer.
         */
        private void annulerEchange(int p1, int p2, int[] affectation) {
            int tmp = affectation[p1];
            affectation[p1] = affectation[p2];
            affectation[p2] = tmp;
        }

        /**
         * Vérifie si une personne donnée est jalouse dans l'affectation courante.
         * Elle est jalouse si au moins un de ses voisins de conflit a une chambre mieux classée que la sienne.
         *
         * @param u           L'indice de la personne à tester.
         * @param affectation Le tableau des chambres attribuées.
         * @return true si la personne est jalouse, false sinon.
         */
        private boolean verifierJalouse(int u, int[] affectation) {
            int rangU = rangs[u][affectation[u]];
            for (int v : voisins[u]) {
                if (rangs[u][affectation[v]] < rangU) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Calcule le coût complet d'une affectation en comptant le nombre total de personnes jalouses.
         *
         * @param affectation Le tableau des chambres attribuées.
         * @return Le nombre total de personnes jalouses.
         */
        private int calculerCoutComplet(int[] affectation) {
            int cout = 0;
            for (int u = 0; u < n; u++) {
                if (verifierJalouse(u, affectation)) {
                    cout++;
                }
            }
            return cout;
        }

        /**
         * Remplit le tableau estJalouse pour l'ensemble du groupe et renvoie le coût initial associé.
         *
         * @param affectation Le tableau des chambres attribuées.
         * @param estJalouse  Le tableau booléen à initialiser.
         * @return Le nombre total de personnes jalouses.
         */
        private int initialiserStatutsJalousie(int[] affectation, boolean[] estJalouse) {
            int cout = 0;
            for (int u = 0; u < n; u++) {
                boolean j = verifierJalouse(u, affectation);
                estJalouse[u] = j;
                if (j) {
                    cout++;
                }
            }
            return cout;
        }

        /**
         * Génère une affectation aléatoire valide en mélangeant les indices de chambres (mélange de Fisher-Yates).
         *
         * @param affectation Le tableau à remplir avec une nouvelle permutation aléatoire.
         */
        private void genererPermutationAleatoire(int[] affectation) {
            for (int i = 0; i < n; i++) {
                affectation[i] = i;
            }
            for (int i = n - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int tmp = affectation[i];
                affectation[i] = affectation[j];
                affectation[j] = tmp;
            }
        }

        /**
         * Tire au sort une personne parmi celles qui sont actuellement jalouses.
         *
         * @param estJalouse Le tableau indiquant quelles personnes sont jalouses.
         * @param nbJalouses Le nombre total de personnes actuellement jalouses (strictement positif).
         * @return L'indice de la personne jalouse sélectionnée.
         */
        private int choisirPersonneJalouse(boolean[] estJalouse, int nbJalouses) {
            int cible = random.nextInt(nbJalouses);
            for (int i = 0; i < n; i++) {
                if (estJalouse[i]) {
                    if (cible == 0) {
                        return i;
                    }
                    cible--;
                }
            }
            return 0;
        }

        /**
         * Tire au sort une personne quelconque différente de la personne exclue.
         *
         * @param exclu L'indice de la personne à ne pas tirer.
         * @return L'indice d'une autre personne du groupe.
         */
        private int choisirAutrePersonne(int exclu) {
            int choix = random.nextInt(n - 1);
            // Si on tombe sur l'indice exclu ou après, on décale de +1 pour couvrir tous les autres indices uniformément
            return (choix >= exclu) ? choix + 1 : choix;
        }

        /**
         * Reconstruit un objet Affectation standard à partir du meilleur tableau interne trouvé.
         *
         * @param groupe L'instance du groupe associé à l'affectation.
         * @return L'objet Affectation final prêt à être affiché ou sauvegardé.
         */
        Affectation construireAffectation(Groupe groupe) {
            Affectation resultat = new Affectation(groupe);
            for (int p = 0; p < n; p++) {
                resultat.attribuerChambre(personnes.get(p), chambres.get(meilleureAffectation[p]));
            }
            return resultat;
        }
    }
}