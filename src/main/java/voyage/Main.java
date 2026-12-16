package main.java.voyage;

import main.java.voyage.exception.FormatFichierException;
import main.java.voyage.io.LecteurFichier;
import main.java.voyage.model.Groupe;
import main.java.voyage.ui.InterfaceTextuelle;

import java.io.IOException;

/**
 * Programme qui lance le projet
 */

public class Main {
    /**
     * Lance l'interface textuelle sur le terminal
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