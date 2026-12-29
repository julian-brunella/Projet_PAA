package test.java.voyage;

import main.java.voyage.exception.FormatFichierException;
import main.java.voyage.io.LecteurFichier;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class LecteurFichierTest {

    private File temp;

    @AfterEach
    void supprimer() {
        if (temp != null && temp.exists()) {
            temp.delete();
        }
    }

    private File ecrireFichier(String contenu) throws IOException {
        temp = File.createTempFile("test", ".txt");
        try (FileWriter fw = new FileWriter(temp)) {
            fw.write(contenu);
        }
        return temp;
    }

    @Test
        //Lit un fichier complet valide et vérifie les personnes, les chambres, les conflits et les préférences
    void testFichierValide() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "chambre(1).\n" +
                        "chambre(2).\n" +
                        "deteste(A, B).\n" +
                        "preferences(A, 1, 2).\n" +
                        "preferences(B, 2, 1).\n"
        );

        Groupe g = LecteurFichier.lireGroupe(f.getAbsolutePath());
        assertEquals(2, g.getPersonnes().size());
        assertEquals(2, g.getNbChambres());

        Personne a = g.getPersonne("A");
        Personne b = g.getPersonne("B");
        assertTrue(g.getVoisinsConflit(a).contains(b));
        assertEquals(Arrays.asList("1", "2"), a.getPreferences());
    }

    @Test
        //Lit un fichier sans aucun conflit et avec une ligne vide au milieu
    void testSansDeteste() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "\n" +
                        "chambre(1).\n" +
                        "chambre(2).\n" +
                        "preferences(A, 1, 2).\n" +
                        "preferences(B, 2, 1).\n"
        );

        Groupe g = LecteurFichier.lireGroupe(f.getAbsolutePath());
        assertTrue(g.getVoisinsConflit(g.getPersonne("A")).isEmpty());
    }

    @Test
        //Essaie de lire un fichier qui n'existe pas et vérifie qu'une IOException est levée
    void testFichierInexistant() {
        assertThrows(IOException.class, () -> LecteurFichier.lireGroupe("existe_pas.txt"));
    }

    @Test
        //Oublie le point final ligne 1 et vérifie que l'erreur indique bien la ligne 1
    void testPointManquant() throws Exception {
        File f = ecrireFichier("personne(A)\n");
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(1, e.getNumeroLigne());
    }

    @Test
        //Écrit une ligne sans parenthèses et vérifie que l'erreur est détectée ligne 1
    void testParenthesesManquantes() throws Exception {
        File f = ecrireFichier("personne A.\n");
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(1, e.getNumeroLigne());
    }

    @Test
        //Déclare une personne après une chambre et vérifie que c'est refusé ligne 3
    void testMauvaisOrdre() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "chambre(1).\n" +
                        "personne(B).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(3, e.getNumeroLigne());
    }

    @Test
        //Met un deteste après les préférences et vérifie le refus ligne 6
    void testDetesteApresPreferences() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "chambre(1).\n" +
                        "chambre(2).\n" +
                        "preferences(A, 1, 2).\n" +
                        "deteste(A, B).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(6, e.getNumeroLigne());
    }

    @Test
        //Utilise un mot-clé inconnu (ami) et vérifie le refus ligne 3
    void testMotCleInconnu() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "chambre(1).\n" +
                        "ami(A, B).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(3, e.getNumeroLigne());
    }

    @Test
        //Met un caractère interdit (_) dans le nom et vérifie le refus ligne 1
    void testNomInvalide() throws Exception {
        File f = ecrireFichier("personne(A_1).\n");
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(1, e.getNumeroLigne());
    }

    @Test
        //Déclare deux fois la même personne et vérifie le refus ligne 2
    void testDoublonPersonne() throws Exception {
        File f = ecrireFichier("personne(A).\npersonne(A).\n");
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(2, e.getNumeroLigne());
    }

    @Test
        //Vérifie qu'une personne ne peut pas se détester elle-même (ligne 3)
    void testAutoDeteste() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "chambre(1).\n" +
                        "deteste(A, A).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(3, e.getNumeroLigne());
    }

    @Test
        //Ajoute deteste(A, B) puis deteste(B, A) et vérifie que le doublon est refusé ligne 6
    void testDoublonDeteste() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "chambre(1).\n" +
                        "chambre(2).\n" +
                        "deteste(A, B).\n" +
                        "deteste(B, A).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(6, e.getNumeroLigne());
    }

    @Test
        //Ne met qu'une chambre dans les préférences de A alors qu'il y en a 2 (ligne 5)
    void testPrefsIncompletes() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "chambre(1).\n" +
                        "chambre(2).\n" +
                        "preferences(A, 1).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(5, e.getNumeroLigne());
    }

    @Test
        //Donne un fichier vide et vérifie l'erreur globale (-1)
    void testFichierVide() throws Exception {
        File f = ecrireFichier("");
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(-1, e.getNumeroLigne());
    }

    @Test
        //Met 2 personnes pour 1 seule chambre et vérifie l'erreur globale (-1)
    void testNbPersonnesChambresDifferent() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "chambre(1).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(-1, e.getNumeroLigne());
    }

    @Test
        //Oublie les préférences de B et vérifie l'erreur globale (-1)
    void testPrefsManquantes() throws Exception {
        File f = ecrireFichier(
                "personne(A).\n" +
                        "personne(B).\n" +
                        "chambre(1).\n" +
                        "chambre(2).\n" +
                        "preferences(A, 1, 2).\n"
        );
        FormatFichierException e = assertThrows(FormatFichierException.class, () ->
                LecteurFichier.lireGroupe(f.getAbsolutePath()));
        assertEquals(-1, e.getNumeroLigne());
    }
}
