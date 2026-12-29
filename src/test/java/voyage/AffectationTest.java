package test.java.voyage;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class AffectationTest {

    @Test
        //Sans conflit entre A et B vérifie que la chambre est bien enregistrée et que le coût est à 0
    void testCoutSansConflit() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.definirPreferences("A", Arrays.asList("1", "2"));
        g.definirPreferences("B", Arrays.asList("1", "2"));

        Affectation aff = new Affectation(g);
        aff.attribuerChambre(g.getPersonne("A"), "1");
        aff.attribuerChambre(g.getPersonne("B"), "2");

        assertEquals("1", aff.getChambre(g.getPersonne("A")));
        assertEquals(0, aff.calculerCout());
    }

    @Test
        //A déteste B et B déteste C avec les mêmes préférences. Vérifie qu'on a bien 2 jaloux
    void testCoutAvecConflit() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterPersonne("C");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.ajouterChambre("3");
        g.ajouterRelationConflit("A", "B");
        g.ajouterRelationConflit("B", "C");
        g.definirPreferences("A", Arrays.asList("1", "2", "3"));
        g.definirPreferences("B", Arrays.asList("1", "2", "3"));
        g.definirPreferences("C", Arrays.asList("1", "2", "3"));

        Affectation aff = new Affectation(g);
        aff.attribuerChambre(g.getPersonne("A"), "3");
        aff.attribuerChambre(g.getPersonne("B"), "2");
        aff.attribuerChambre(g.getPersonne("C"), "1");

        // A jalouse B et B jalouse C
        assertEquals(2, aff.calculerCout());
    }

    @Test
        //Copie l'affectation puis échange A et B. Vérifie que l'originale ne bouge pas
    void testCopieEtEchange() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.ajouterRelationConflit("A", "B");
        g.definirPreferences("A", Arrays.asList("1", "2"));
        g.definirPreferences("B", Arrays.asList("1", "2"));

        Personne a = g.getPersonne("A");
        Personne b = g.getPersonne("B");

        Affectation aff = new Affectation(g);
        aff.attribuerChambre(a, "1");
        aff.attribuerChambre(b, "2");

        Affectation copie = new Affectation(aff);
        copie.echangerChambres(a, b);

        assertEquals("1", aff.getChambre(a));
        assertEquals("2", copie.getChambre(a));
        assertEquals("1", copie.getChambre(b));
        assertEquals(1, copie.calculerCout());
    }

    @Test
        //Vérifie que la méthode afficher renvoie bien du texte non vide
    void testToString() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterChambre("1");
        g.definirPreferences("A", Arrays.asList("1"));

        Affectation aff = new Affectation(g);
        aff.attribuerChambre(g.getPersonne("A"), "1");

        assertNotNull(aff.toString());
        assertFalse(aff.toString().trim().isEmpty());
    }
}
