package test.java.voyage;

import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class GroupeTest {

    @Test
        //Ajoute 2 personnes et 2 chambres et vérifie qu'elles sont bien enregistrées
    void testAjout() throws Exception{
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");

        assertEquals(2, g.getPersonnes().size());
        assertEquals(2, g.getNbChambres());
        assertEquals("A", g.getPersonne("A").getNom());
        assertNull(g.getPersonne("Z"));
        assertTrue(g.getChambres().contains("1"));
    }

    @Test
        //Vérifie qu'un conflit entre A et B est bien enregistré dans les deux sens
    void testConflitSymetrique() throws Exception{
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterRelationConflit("A", "B");

        Personne a = g.getPersonne("A");
        Personne b = g.getPersonne("B");
        assertTrue(g.getVoisinsConflit(a).contains(b));
        assertTrue(g.getVoisinsConflit(b).contains(a));
    }

    @Test
        //Vérifie le suivi des personnes qui n'ont pas encore de préférences complètes
    void testPreferences() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");

        assertEquals(2, g.obtenirPersonnesSansPreferencesValides().size());

        g.definirPreferences("A", Arrays.asList("1", "2"));
        assertTrue(g.getPersonne("A").aDesPreferencesCompletes(2));
        assertEquals(1, g.obtenirPersonnesSansPreferencesValides().size());

        g.definirPreferences("B", Arrays.asList("2", "1"));
        assertTrue(g.obtenirPersonnesSansPreferencesValides().isEmpty());
    }
}
