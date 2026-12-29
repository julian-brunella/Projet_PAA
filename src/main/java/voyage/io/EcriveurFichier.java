package main.java.voyage.io;

import main.java.voyage.exception.SaisieInvalideException;
import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Sauvegarde un groupe et son affectation courante dans un fichier texte au format du projet.
 */
public class EcriveurFichier {

    /**
     * Constructeur privé empêchant l'instanciation de la classe utilitaire EcriveurFichier (pour éviter le warning lors de la génération de la Javadoc).
     */
    private EcriveurFichier() {
    }

    /**
     * Sauvegarde la description complète du groupe (personnes, chambres, relations de conflit, préférences) suivie de l'affectation actuelle dans un fichier texte.
     *
     * @param cheminSortie chemin du fichier texte qui enregistrera la solution
     * @param cheminEntree chemin du fichier d'origine contenant le groupe (peut être null)
     * @param groupe       le groupe à sauvegarder
     * @param affectation  l'affectation des chambres du groupe
     * @throws SaisieInvalideException levée si le nom du fichier est vide, désigne un dossier ou correspond au fichier d'entrée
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
            // Personnes
            for (Personne p : groupe.getPersonnes()) {
                bw.write("personne(" + p.getNom() + ").");
                bw.newLine();
            }

            // Chambres
            for (String chambre : groupe.getChambres()) {
                bw.write("chambre(" + chambre + ").");
                bw.newLine();
            }

            // Relations de conflit (une seule fois par paire symétrique)
            Set<Personne> dejaTraitees = new HashSet<>();
            for (Personne p : groupe.getPersonnes()) {
                for (Personne voisin : groupe.getVoisinsConflit(p)) {
                    if (!voisin.equals(p) && !dejaTraitees.contains(voisin)) {
                        bw.write("deteste(" + p.getNom() + ", " + voisin.getNom() + ").");
                        bw.newLine();
                    }
                }
                dejaTraitees.add(p);
            }

            // Préférences
            for (Personne p : groupe.getPersonnes()) {
                List<String> prefs = p.getPreferences();
                if (prefs != null && !prefs.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("preferences(").append(p.getNom());
                    for (String chambre : prefs) {
                        sb.append(", ").append(chambre);
                    }
                    sb.append(").");
                    bw.write(sb.toString());
                    bw.newLine();
                }
            }

            // Affectations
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