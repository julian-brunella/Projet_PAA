package test.java.voyage;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;
import main.java.voyage.solver.SolveurApproximatif;
import main.java.voyage.solver.SolveurNaif;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class SolveurApproximatifTest {

    private void verifier(Groupe g, Affectation aff) {
        Set<String> prises = new HashSet<>();
        for (Personne p : g.getPersonnes()) {
            String c = aff.getChambre(p);
            assertNotNull(c);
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
        //Vérifie qu'un nombre d'itérations négatif est refusé
    void testKNegatif() {
        assertThrows(IllegalArgumentException.class, () -> new SolveurApproximatif(-1));
    }

    @Test
        //Avec 0 essai, doit donner le même coût que le solveur naïf
    void testKZero() throws Exception {
        Groupe g = genererGroupe(6, 1);
        int coutNaif = new SolveurNaif().solve(g).calculerCout();
        Affectation aff = new SolveurApproximatif(0).solve(g);

        verifier(g, aff);
        assertEquals(coutNaif, aff.calculerCout());
    }

    @Test
        //Avec les paramètres par défaut sur 10 personnes, doit faire au moins aussi bien que le naïf
    void testConstructeurDefaut() throws Exception {
        Groupe g = genererGroupe(10, 2);
        int coutNaif = new SolveurNaif().solve(g).calculerCout();
        Affectation aff = new SolveurApproximatif().solve(g);

        verifier(g, aff);
        assertTrue(aff.calculerCout() <= coutNaif);
    }

    @Test
        //Sur 2 personnes sans conflit, vérifie que la solution trouvée a un coût de 0
    void testSansConflit() throws Exception {
        Groupe g = new Groupe();
        g.ajouterPersonne("A");
        g.ajouterPersonne("B");
        g.ajouterChambre("1");
        g.ajouterChambre("2");
        g.definirPreferences("A", Arrays.asList("1", "2"));
        g.definirPreferences("B", Arrays.asList("1", "2"));

        Affectation aff = new SolveurApproximatif(200).solve(g);
        verifier(g, aff);
        assertEquals(0, aff.calculerCout());
    }
}
