package main.java.voyage.solver;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Implémentation de l'algorithme approximatif de la partie 2 du projet : utilise l'algorithme naïf de la partie 1 et effectue k tentatives d'échanges entre 2 personnes en conflit aléatoires
 */

public class SolveurApproximatif implements Solveur {
    private static final int K = 1000;
    private final int k;
    private final Random random;

    /**
     * Construit le solveur avec le nombre d'itérations par défaut (1000).
     */
    public SolveurApproximatif() {
        this(K);
    }

    /**
     * Construit le solveur si l'utilisateur donne un nombre d'itérations
     *
     * @param k nombre d'itérations (positif)
     */

    public SolveurApproximatif(int k) {
        if (k < 0) {
            throw new IllegalArgumentException("Le nombre d'itérations doit être positif.");
        }
        this.k = k;
        this.random = new Random();
    }

    /**
     * Construit le groupe avec le solveur naïf et recherche une affectation pour effectuer un échange
     *
     * @param groupe ensemble des personnes avec leurs interactions
     * @return L'affectation trouvée après k tentatives d'amélioration
     */
    @Override
    public Affectation solve(Groupe groupe) {
        //Initialisation du groupe avec le solveur naïf
        Solveur solveurNaif = new SolveurNaif();
        Affectation solutionCourante = solveurNaif.solve(groupe);
        int coutCourant = solutionCourante.calculerCout();

        List<Personne> personnes = groupe.getPersonnes();
        // On arrête si la solution optimale est déjà trouvée
        if (personnes.size() < 2 || coutCourant == 0) {
            return solutionCourante;
        }

        for (int i = 0; i < k; i++) {
            Personne p = personnes.get(random.nextInt(personnes.size()));
            Set<Personne> voisinsSet = groupe.getVoisinsConflit(p);

            if (voisinsSet.isEmpty()) {
                continue;
            }
            List<Personne> voisins = new ArrayList<>(voisinsSet);
            Personne q = voisins.get(random.nextInt(voisins.size()));

            Affectation solutionCandidate = new Affectation(solutionCourante);
            solutionCandidate.echangerChambres(p, q);

            //L'affectation candidate est uniquement gardée si elle est meilleure que l'affectation d'origine
            int coutCandidate = solutionCandidate.calculerCout();
            if (coutCourant > coutCandidate) {
                solutionCourante = solutionCandidate;
                coutCourant = coutCandidate;

                //Petit ajout d'optimisation, on arrête si la solution optimale est trouvée
                if (coutCourant == 0) {
                    break;
                }
            }
        }
        return solutionCourante;
    }
}