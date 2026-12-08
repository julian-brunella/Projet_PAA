package main.java.voyage.solver;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;

/**
 * Interface commun à tous les algorithmes de résolution.
 */
public interface Solveur {
    Affectation solve(Groupe groupe);
}