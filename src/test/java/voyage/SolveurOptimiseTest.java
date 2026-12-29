package test.java.voyage;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;
import main.java.voyage.solver.SolveurNaif;
import main.java.voyage.solver.SolveurOptimise;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class SolveurOptimiseTest {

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

    private Groupe genererGroupe(int n, int seed) throws Exception {
        Random r = new Random(seed);
        Groupe g = new Groupe();
        List<String> chambres = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            g.ajouterPersonne("P" + i);
            g.ajouterChambre("C" + i);
            chambres.add("C" + i);
        }
        for (int i = 0; i < n; i++) {
            List<String> prefs = new ArrayList<>(chambres);
            Collections.shuffle(prefs, r);
            g.definirPreferences("P" + i, prefs);
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (r.nextDouble() < 0.35) {
                    g.ajouterRelationConflit("P" + i, "P" + j);
                }
            }
        }
        return g;
    }

    @Test
        //Cas avec 1 personne et 1 chambre, vérifie que le coût est à 0
    void testUnePersonne() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterChambre("1");
        g.definirPreferences("A", Arrays.asList("1"));

        Affectation aff = new SolveurOptimise().solve(g);
        verifier(g, aff);
        assertEquals(0, aff.calculerCout());
    }

    @Test
        //3 personnes en conflit mais avec des premiers choix différents, doit trouver 0 jaloux
    void testDejaOptimal() throws Exception {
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
        g.definirPreferences("B", Arrays.asList("2", "1", "3"));
        g.definirPreferences("C", Arrays.asList("3", "2", "1"));

        Affectation aff = new SolveurOptimise().solve(g);
        verifier(g, aff);
        assertEquals(0, aff.calculerCout());
    }

    @Test
        //Tout le monde se déteste et veut la chambre 1. Le minimum possible est 2 jaloux
    void testClique3() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterPersonne("C");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.ajouterChambre("3");
        g.ajouterRelationConflit("A", "B");
        g.ajouterRelationConflit("B", "C");
        g.ajouterRelationConflit("A", "C");

        List<String> prefs = Arrays.asList("1", "2", "3");
        g.definirPreferences("A", prefs);
        g.definirPreferences("B", prefs);
        g.definirPreferences("C", prefs);

        Affectation aff = new SolveurOptimise().solve(g);
        verifier(g, aff);
        assertEquals(2, aff.calculerCout());
    }

    @Test
        //Cas où le naïf fait 2 alors que A=3, B=2, C=1, D=4 donne 0
    void testExactMieuxQueGlouton() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterPersonne("C");
        g.ajouterPersonne("D");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.ajouterChambre("3");
        g.ajouterChambre("4");
        g.ajouterRelationConflit("A", "B");
        g.ajouterRelationConflit("C", "D");

        g.definirPreferences("A", Arrays.asList("1", "3", "2", "4"));
        g.definirPreferences("B", Arrays.asList("1", "2", "3", "4"));
        g.definirPreferences("C", Arrays.asList("2", "1", "3", "4"));
        g.definirPreferences("D", Arrays.asList("3", "4", "1", "2"));

        Affectation aff = new SolveurOptimise().solve(g);
        verifier(g, aff);
        assertEquals(0, aff.calculerCout());
    }

    @Test
        //Teste un groupe de 15 personnes (recuit simulé + 2-opt) et compare avec le naïf
    void testGroupeMoyen() throws Exception {
        Groupe g = genererGroupe(15, 3);
        int coutNaif = new SolveurNaif().solve(g).calculerCout();
        Affectation aff = new SolveurOptimise().solve(g);

        verifier(g, aff);
        assertTrue(aff.calculerCout() <= coutNaif);
    }

    @Test
        //Teste un groupe de 60 personnes (recuit simulé sans 2-opt) et compare avec le naïf
    void testGrandGroupe() throws Exception {
        Groupe g = genererGroupe(60, 5);
        int coutNaif = new SolveurNaif().solve(g).calculerCout();
        Affectation aff = new SolveurOptimise().solve(g);

        verifier(g, aff);
        assertTrue(aff.calculerCout() <= coutNaif);
    }
}
