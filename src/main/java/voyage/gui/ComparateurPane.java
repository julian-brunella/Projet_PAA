package main.java.voyage.gui;

import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.solver.Solveur;
import main.java.voyage.solver.SolveurApproximatif;
import main.java.voyage.solver.SolveurNaif;
import main.java.voyage.solver.SolveurOptimise;

/**
 * Panneau secondaire permettant de comparer les trois algorithmes de résolution
 * (Naïf, Approximatif et Optimisé) sur le groupe actuellement chargé.
 *
 * Liste des méthodes :
 * <ul>
 *   <li>ajouterCellule : place un Label à une ligne et une colonne données dans le GridPane.</li>
 * </ul>
 */
public class ComparateurPane extends BorderPane {

    private final Stage stage;
    private final Scene scenePrincipale;

    /**
     * Constructeur de ComparateurPane.
     * Exécute les trois solveurs sur le groupe, affiche leurs coûts et temps d'exécution
     * dans un GridPane, et place un bouton Retour en bas de la fenêtre.
     *
     * @param stage           La fenêtre principale de l'application.
     * @param scenePrincipale La scène d'origine à réafficher lors du clic sur Retour.
     * @param groupe          Le groupe de participants sur lequel comparer les algorithmes.
     */
    public ComparateurPane(Stage stage, Scene scenePrincipale, Groupe groupe) {
        this.stage = stage;
        this.scenePrincipale = scenePrincipale;
        this.setStyle("-fx-padding: 15;");

        // Titre en haut
        Label titre = new Label("Comparaison des solutions (" + groupe.getPersonnes().size() + " personnes)");
        titre.setStyle("-fx-font-weight: bold;");
        this.setTop(titre);

        // Exécution des 3 solveurs
        String[] noms = {"Naïf", "Approximatif", "Optimisé"};
        Solveur[] solveurs = {
                new SolveurNaif(),
                new SolveurApproximatif(),
                new SolveurOptimise()
        };

        int[] couts = new int[solveurs.length];
        double[] tempsMs = new double[solveurs.length];
        int meilleurCout = Integer.MAX_VALUE;

        for (int i = 0; i < solveurs.length; i++) {
            long debut = System.nanoTime();
            Affectation res = solveurs[i].solve(groupe);
            long fin = System.nanoTime();

            couts[i] = res.calculerCout();
            tempsMs[i] = (fin - debut) / 1_000_000.0;

            if (couts[i] < meilleurCout) {
                meilleurCout = couts[i];
            }
        }

        // Grille des résultats au centre (4 lignes x 3 colonnes)
        GridPane grille = new GridPane();
        grille.setHgap(25);
        grille.setVgap(10);
        grille.setStyle("-fx-padding: 15 0 15 0;");

        // En-têtes (ligne 0)
        Label enteteAlgo = new Label("Algorithme");
        Label enteteCout = new Label("Nombre de jaloux");
        Label enteteTemps = new Label("Temps (ms)");
        enteteAlgo.setStyle("-fx-font-weight: bold;");
        enteteCout.setStyle("-fx-font-weight: bold;");
        enteteTemps.setStyle("-fx-font-weight: bold;");

        ajouterCellule(grille, enteteAlgo, 0, 0);
        ajouterCellule(grille, enteteCout, 0, 1);
        ajouterCellule(grille, enteteTemps, 0, 2);

        // Lignes de résultats (lignes 1 à 3)
        for (int i = 0; i < solveurs.length; i++) {
            Label labNom = new Label(noms[i]);
            Label labCout = new Label(String.valueOf(couts[i]));
            Label labTemps = new Label(String.format("%.2f ms", tempsMs[i]));

            if (couts[i] == meilleurCout) {
                labCout.setTextFill(Color.GREEN);
            }

            ajouterCellule(grille, labNom, i + 1, 0);
            ajouterCellule(grille, labCout, i + 1, 1);
            ajouterCellule(grille, labTemps, i + 1, 2);
        }

        this.setCenter(grille);

        // Bouton retour en bas
        Button boutonRetour = new Button("Retour");
        boutonRetour.setOnAction(new RetourHandler());
        this.setBottom(boutonRetour);
    }

    /**
     * Place un Label dans le GridPane à la ligne et la colonne indiquées.
     *
     * @param grille  Le GridPane cible.
     * @param label   Le Label à insérer.
     * @param ligne   L'indice de ligne (à partir de 0).
     * @param colonne L'indice de colonne (à partir de 0).
     */
    private void ajouterCellule(GridPane grille, Label label, int ligne, int colonne) {
        GridPane.setRowIndex(label, ligne);
        GridPane.setColumnIndex(label, colonne);
        grille.getChildren().add(label);
    }

    /**
     * Gestionnaire d'événement associé au bouton "Retour".
     * Replace la scène principale dans la fenêtre.
     */
    private class RetourHandler implements EventHandler<ActionEvent> {
        @Override
        public void handle(ActionEvent event) {
            stage.setScene(scenePrincipale);
            stage.sizeToScene();
            stage.show();
        }
    }
}