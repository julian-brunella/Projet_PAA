package main.java.voyage.solver;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;

/**
 * Interface commune à tous les algorithmes de résolution.
 */
public interface Solveur {
    /**
     * Calcule une affectation des chambres pour le groupe donné.
     *
     * @param groupe L'instance du groupe de personnes dans le problème.
     * @return L'affectation proposée par l'algorithme.
     */
    Affectation solve(Groupe groupe);
}