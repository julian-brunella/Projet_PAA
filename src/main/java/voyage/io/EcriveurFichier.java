package main.java.voyage.io;

import main.java.voyage.exception.SaisieInvalideException;
import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Sauvegarde le groupe d'un fichier dans un fichier texte
 */
public class EcriveurFichier {
    /**
     * Sauvegarde le groupe actuel dans un fichier texte
     *
     * @param cheminSortie chemin du fichier texte qui enregistrera le groupe
     * @param cheminEntree chemin du fichier d'origine contenant le groupe
     * @param groupe       le groupe du fichier de cheminEntree
     * @param affectation  L'affectation des chambres du groupe
     * @throws SaisieInvalideException levée si le nom du fichier est vide ou s'il existe un fichier identique au fichier d'entrée
     * @throws IOException             levée si une erreur d'écriture survient
     */

    public static void sauvegarderAffectation(String cheminSortie, String cheminEntree, Groupe groupe, Affectation affectation)
            throws SaisieInvalideException, IOException {

        if (cheminSortie == null || cheminSortie.trim().isEmpty()) {
            throw new SaisieInvalideException("Erreur, le nom du fichier est vide.");
        }

        File fichierSortie = new File(cheminSortie.trim());
        if (fichierSortie.isDirectory()) {
            throw new SaisieInvalideException("Erreur, le chemin indiqué mène à un dossier, pas un fichier.");
        }

        if (cheminEntree != null && !cheminEntree.trim().isEmpty()) {
            File fichierEntree = new File(cheminEntree.trim());
            if (fichierSortie.getCanonicalFile().equals(fichierEntree.getCanonicalFile())) {
                throw new SaisieInvalideException("Erreur, le fichier de sauvegarde est le même que celui d'origine.");
            }
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(fichierSortie))) {
            for (Personne p : groupe.getPersonnes()) {
                String chambre = affectation.getChambre(p);
                if (chambre != null) {
                    bw.write("affectation(" + p.getNom() + ", " + chambre + ").");
                    bw.newLine();
                }
            }
        }
    }
}