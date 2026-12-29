package test.java.voyage;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;
import main.java.voyage.solver.SolveurNaif;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class SolveurNaifTest {

    private void verifier(Groupe g, Affectation aff) {
        Set<String> prises = new HashSet<>();
        for (Personne p : g.getPersonnes()) {
            String c = aff.getChambre(p);
            assertNotNull(c);
            assertTrue(g.getChambres().contains(c));
            assertTrue(prises.add(c));
        }
        assertEquals(g.getNbChambres(), prises.size());
    }

    @Test
        //Cas simple avec 1 personne et 1 chambre, vérifie que le coût vaut 0
    void testUnePersonne() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterChambre("1");
        g.definirPreferences("A", Arrays.asList("1"));

        Affectation aff = new SolveurNaif().solve(g);
        verifier(g, aff);
        assertEquals(0, aff.calculerCout());
    }

    @Test
        //2 personnes sans conflit avec des choix différents, doit donner 0 jaloux
    void testSansConflit() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.definirPreferences("A", Arrays.asList("1", "2"));
        g.definirPreferences("B", Arrays.asList("2", "1"));

        Affectation aff = new SolveurNaif().solve(g);
        verifier(g, aff);
        assertEquals(0, aff.calculerCout());
    }

    @Test
        //3 personnes avec conflits et mêmes préférences, vérifie que la solution est valide
    void testAvecConflits() throws Exception {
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

        Affectation aff = new SolveurNaif().solve(g);
        verifier(g, aff);
        assertTrue(aff.calculerCout() <= 3);
    }
}
