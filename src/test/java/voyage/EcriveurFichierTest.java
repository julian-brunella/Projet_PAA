package test.java.voyage;

import main.java.voyage.exception.SaisieInvalideException;
import main.java.voyage.io.EcriveurFichier;
import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EcriveurFichierTest {

    private File entree;
    private File sortie;

    @AfterEach
    void supprimer() {
        if (entree != null && entree.exists()) entree.delete();
        if (sortie != null && sortie.exists()) sortie.delete();
    }

    private Groupe groupeSimple() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.ajouterRelationConflit("A", "B");
        g.definirPreferences("A", Arrays.asList("1", "2"));
        g.definirPreferences("B", Arrays.asList("2", "1"));
        return g;
    }

    private Affectation affectationSimple(Groupe g) {
        Affectation aff = new Affectation(g);
        aff.attribuerChambre(g.getPersonne("A"), "1");
        aff.attribuerChambre(g.getPersonne("B"), "2");
        return aff;
    }

    private List<String> lireLignes(File f) throws Exception {
        List<String> res = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String l;
            while ((l = br.readLine()) != null) {
                if (!l.trim().isEmpty()) {
                    res.add(l);
                }
            }
        }
        return res;
    }

    @Test
        // Enregistre le groupe complet puis les affectations de A et B et vérifie l'ordre des sections
    void testSauvegarde() throws Exception {
        Groupe g = groupeSimple();
        Affectation aff = affectationSimple(g);
        entree = File.createTempFile("in_", ".txt");
        sortie = File.createTempFile("out_", ".txt");

        EcriveurFichier.sauvegarderAffectation(sortie.getAbsolutePath(), entree.getAbsolutePath(), g, aff);

        List<String> lignes = lireLignes(sortie);
        assertEquals(9, lignes.size());
        assertTrue(lignes.subList(0, 2).contains("personne(A)."));
        assertTrue(lignes.subList(0, 2).contains("personne(B)."));
        assertTrue(lignes.subList(2, 4).contains("chambre(1)."));
        assertTrue(lignes.subList(2, 4).contains("chambre(2)."));
        assertTrue(lignes.get(4).equals("deteste(A, B).") || lignes.get(4).equals("deteste(B, A)."));
        assertTrue(lignes.subList(5, 7).contains("preferences(A, 1, 2)."));
        assertTrue(lignes.subList(5, 7).contains("preferences(B, 2, 1)."));
        assertTrue(lignes.subList(7, 9).contains("affectation(A, 1)."));
        assertTrue(lignes.subList(7, 9).contains("affectation(B, 2)."));
    }

    @Test
        // Sauvegarde sans fichier d'entrée et vérifie que toutes les lignes du groupe et des affectations sont écrites
    void testSansFichierEntree() throws Exception {
        Groupe g = groupeSimple();
        Affectation aff = affectationSimple(g);
        sortie = File.createTempFile("out_", ".txt");

        EcriveurFichier.sauvegarderAffectation(sortie.getAbsolutePath(), null, g, aff);
        assertEquals(9, lireLignes(sortie).size());
    }

    @Test
        // A a une chambre mais pas B. Vérifie que le groupe et la ligne de A sont écrits sans erreur
    void testAffectationIncomplete() throws Exception {
        Groupe g = groupeSimple();
        Affectation aff = new Affectation(g);
        aff.attribuerChambre(g.getPersonne("A"), "1");
        sortie = File.createTempFile("out_", ".txt");

        EcriveurFichier.sauvegarderAffectation(sortie.getAbsolutePath(), null, g, aff);
        List<String> lignes = lireLignes(sortie);
        assertEquals(8, lignes.size());
        assertEquals("affectation(A, 1).", lignes.get(7));
    }

    @Test
        // Essaie de sauvegarder le fichier sans nom ou uniquement avec des espaces et s'assure que cela ne marche pas
    void testNomVide() throws Exception {
        Groupe g = groupeSimple();
        Affectation aff = affectationSimple(g);

        assertThrows(SaisieInvalideException.class, () ->
                EcriveurFichier.sauvegarderAffectation(null, null, g, aff));
        assertThrows(SaisieInvalideException.class, () ->
                EcriveurFichier.sauvegarderAffectation("   ", null, g, aff));
    }

    @Test
        // Donne un dossier au lieu d'un fichier et vérifie que cela est refusé
    void testCheminDossier() throws Exception {
        Groupe g = groupeSimple();
        Affectation aff = affectationSimple(g);
        String dossier = System.getProperty("java.io.tmpdir");

        assertThrows(SaisieInvalideException.class, () ->
                EcriveurFichier.sauvegarderAffectation(dossier, null, g, aff));
    }

    @Test
        // Essaie d'écrire sur le fichier d'entrée et vérifie que c'est refusé
    void testMemeFichier() throws Exception {
        Groupe g = groupeSimple();
        Affectation aff = affectationSimple(g);
        entree = File.createTempFile("in_", ".txt");

        assertThrows(SaisieInvalideException.class, () ->
                EcriveurFichier.sauvegarderAffectation(entree.getAbsolutePath(), entree.getAbsolutePath(), g, aff));

        // meme fichier via ./
        String autreChemin = entree.getParent() + File.separator + "." + File.separator + entree.getName();
        assertThrows(SaisieInvalideException.class, () ->
                EcriveurFichier.sauvegarderAffectation(autreChemin, entree.getAbsolutePath(), g, aff));
    }
}