package main.java.voyage.solver;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;

import java.util.Set;

/**
 * Implémentation de l'algorithme naïf pour résoudre le problème d'affectation de chambres pour le voyage.
 * Chaque participant reçoit sa chambre préférée parmi celles encore disponibles.
 * <p>
 * Liste des méthodes :
 * <ul>
 *   <li>solve : résout le problème de manière gloutonne (non-optimale).</li>
 * </ul>
 */
public class SolveurNaif implements Solveur {

    /**
     * Constructeur par défaut de SolveurNaif.
     */
    public SolveurNaif() {
    }

    /**
     * Résout de manière naïve (non-optimale) le problème d'attribution des chambres.
     *
     * @param groupe L'instance du groupe de personnes dans le problème.
     * @return Une affectation initiale (non-optimale) qui résout le problème.
     */
    @Override
    public Affectation solve(Groupe groupe) {
        // On crée l'affectation que l'on va renvoyer à la fin
        Affectation affectation = new Affectation(groupe);

        // On récupère une copie de l'ensemble des chambres du groupe pour suivre celles qui restent disponibles
        Set<String> chambresDisponibles = groupe.getChambres();

        // On parcourt l'ensemble de toutes les personnes du voyage
        for (Personne personne : groupe.getPersonnes()) {
            // Pour chaque personne, on parcourt ses préférences de la plus appréciée à la moins appréciée
            for (String chambreVoulue : personne.getPreferences()) {
                // Si la chambre regardée est encore disponible, on lui attribue celle-ci
                if (chambresDisponibles.contains(chambreVoulue)) {
                    affectation.attribuerChambre(personne, chambreVoulue);
                    chambresDisponibles.remove(chambreVoulue);
                    // On met fin à la boucle interne puisqu'une chambre a été trouvée pour cette personne
                    break;
                }
            }
        }

        // On renvoie l'affectation initiale construite
        return affectation;
    }
}