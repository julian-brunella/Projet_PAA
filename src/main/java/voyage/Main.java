package main.java.voyage;

import main.java.voyage.exception.FormatFichierException;
import main.java.voyage.io.LecteurFichier;
import main.java.voyage.model.Groupe;
import main.java.voyage.ui.InterfaceTextuelle;

import java.io.IOException;

/**
 * Programme qui lance le projet.
 */

public class Main {

    /**
     * Constructeur privé empêchant l'instanciation de la classe utilitaire Main (pour éviter le warning lors de la génération de la Javadoc).
     */
    private Main() {
    }

    /**
     * Lance le mode manuel (Partie 1) sans argument,
     * ou charge un fichier texte (Partie 2) si un chemin de fichier est fourni.
     *
     * @param args Arguments de la ligne de commande (aucun ou chemin du fichier de groupe).
     */
    public static void main(String[] args) {
        InterfaceTextuelle interfaceTextuelle = new InterfaceTextuelle();

        if (args.length == 0) {
            // Aucun argument : Partie 1
            interfaceTextuelle.demarrer();
        } else if (args.length == 1) {
            // Un argument : Partie 2
            String cheminFichier = args[0];
            try {
                Groupe groupe = LecteurFichier.lireGroupe(cheminFichier);
                interfaceTextuelle.demarrerPartie2(groupe, cheminFichier);
            } catch (FormatFichierException | IOException e) {
                System.out.println(e.getMessage());
            }
        } else {
            // Plus d'un argument : erreur
            System.out.println("Erreur : trop d'arguments fournis. Indiquez uniquement le chemin d'un fichier (ou aucun argument pour le mode manuel).");
        }
    }
}