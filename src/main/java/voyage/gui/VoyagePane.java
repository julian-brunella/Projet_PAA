package main.java.voyage.gui;

import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import main.java.voyage.exception.FormatFichierException;
import main.java.voyage.exception.SaisieInvalideException;
import main.java.voyage.io.EcriveurFichier;
import main.java.voyage.io.LecteurFichier;
import main.java.voyage.model.Affectation;
import main.java.voyage.model.Groupe;
import main.java.voyage.solver.Solveur;
import main.java.voyage.solver.SolveurApproximatif;
import main.java.voyage.solver.SolveurNaif;
import main.java.voyage.solver.SolveurOptimise;

import java.io.IOException;

/**
 * Panneau principal de l'interface graphique.
 * Permet de charger un fichier de groupe, lancer une résolution automatique, comparer les trois algorithmes et sauvegarder la solution.
 *
 * Liste des méthodes :
 * <ul>
 *   <li>mettreAJourAffichage : actualise la zone d'affectation et le label du nombre de jaloux.</li>
 *   <li>afficherMessage : affiche un message d'information ou d'erreur dans le label du bas.</li>
 * </ul>
 */
public class VoyagePane extends BorderPane {

    // Fenêtre principale (pour changer de Scene vers le comparateur)
    private final Stage stage;

    // Données métier chargées
    private Groupe groupe;
    private Affectation affectation;
    private String cheminFichierEntree;

    // Composants graphiques réutilisés dans les gestionnaires
    private final TextField champFichier;
    private final TextArea zoneAffectation;
    private final Label labelCout;
    private final RadioButton radioOptimise;
    private final RadioButton radioApproximatif;
    private final TextField champSauvegarde;
    private final Label labelMessage;

    /**
     * Constructeur de VoyagePane.
     * Crée et place tous les composants dans les zones du BorderPane,
     * puis associe les gestionnaires d'événements.
     *
     * @param stage La fenêtre principale de l'application.
     */
    public VoyagePane(Stage stage) {
        this.stage = stage;
        this.setStyle("-fx-padding: 10;");

        // Haut : chargement du fichier
        FlowPane panneauHaut = new FlowPane();
        panneauHaut.setHgap(8);
        panneauHaut.setVgap(8);

        Label labelFichier = new Label("Fichier :");
        champFichier = new TextField();
        champFichier.setPrefColumnCount(25);
        Button boutonCharger = new Button("Charger");
        boutonCharger.setOnAction(new ChargerHandler());

        panneauHaut.getChildren().addAll(labelFichier, champFichier, boutonCharger);
        this.setTop(panneauHaut);

        // Centre : affichage de l'affectation
        zoneAffectation = new TextArea();
        zoneAffectation.setPrefRowCount(12);
        zoneAffectation.setEditable(false);
        this.setCenter(zoneAffectation);

        // Droite : coût, choix du solveur et comparaison
        VBox panneauDroite = new VBox(8);
        panneauDroite.setStyle("-fx-padding: 0 0 0 10;");

        labelCout = new Label("Nombre de jaloux : -");

        Label labelSolveur = new Label("Algorithme :");
        ToggleGroup groupeSolveurs = new ToggleGroup();

        radioOptimise = new RadioButton("Optimisé");
        radioOptimise.setToggleGroup(groupeSolveurs);
        radioOptimise.setSelected(true);

        radioApproximatif = new RadioButton("Approximatif");
        radioApproximatif.setToggleGroup(groupeSolveurs);

        RadioButton radioNaif = new RadioButton("Naïf");
        radioNaif.setToggleGroup(groupeSolveurs);

        Button boutonResoudre = new Button("Résolution automatique");
        boutonResoudre.setOnAction(new ResoudreHandler());

        Button boutonComparer = new Button("Comparer les solutions");
        boutonComparer.setOnAction(new ComparerHandler());

        panneauDroite.getChildren().addAll(
                labelCout,
                labelSolveur,
                radioOptimise,
                radioApproximatif,
                radioNaif,
                boutonResoudre,
                boutonComparer
        );
        this.setRight(panneauDroite);

        // Bas : sauvegarde et messages
        VBox panneauBas = new VBox(8);
        panneauBas.setStyle("-fx-padding: 10 0 0 0;");

        FlowPane ligneSauvegarde = new FlowPane();
        ligneSauvegarde.setHgap(8);
        ligneSauvegarde.setVgap(8);

        Label labelSauvegarde = new Label("Sauvegarder dans :");
        champSauvegarde = new TextField();
        champSauvegarde.setPrefColumnCount(20);
        Button boutonSauvegarder = new Button("Sauvegarder");
        boutonSauvegarder.setOnAction(new SauvegarderHandler());

        ligneSauvegarde.getChildren().addAll(labelSauvegarde, champSauvegarde, boutonSauvegarder);

        labelMessage = new Label("Indiquez le chemin d'un fichier puis cliquez sur Charger.");

        panneauBas.getChildren().addAll(ligneSauvegarde, labelMessage);
        this.setBottom(panneauBas);
    }

    /**
     * Met à jour la zone de texte de l'affectation et le label affichant le coût courant.
     */
    private void mettreAJourAffichage() {
        zoneAffectation.setText(affectation.toString());
        labelCout.setText("Nombre de jaloux : " + affectation.calculerCout());
    }

    /**
     * Affiche un message dans la barre du bas avec une couleur adaptée.
     *
     * @param texte  Le message à afficher.
     * @param erreur true pour afficher le message en rouge, false pour l'afficher en vert.
     */
    private void afficherMessage(String texte, boolean erreur) {
        labelMessage.setText(texte);
        if (erreur) {
            labelMessage.setTextFill(Color.RED);
        } else {
            labelMessage.setTextFill(Color.GREEN);
        }
    }

    /**
     * Gestionnaire d'événement associé au bouton "Charger".
     * Lit le fichier indiqué dans champFichier et initialise une première affectation naïve.
     */
    private class ChargerHandler implements EventHandler<ActionEvent> {
        @Override
        public void handle(ActionEvent event) {
            String chemin = champFichier.getText().trim();
            if (chemin.isEmpty()) {
                afficherMessage("Erreur : veuillez entrer un chemin de fichier.", true);
                return;
            }

            try {
                groupe = LecteurFichier.lireGroupe(chemin);
                cheminFichierEntree = chemin;

                Solveur solveurInitial = new SolveurNaif();
                affectation = solveurInitial.solve(groupe);

                mettreAJourAffichage();
                afficherMessage("Fichier chargé (" + groupe.getPersonnes().size() + " personnes).", false);
            } catch (FormatFichierException | IOException e) {
                afficherMessage(e.getMessage(), true);
            }
        }
    }

    /**
     * Gestionnaire d'événement associé au bouton "Résolution automatique".
     * Exécute le solveur sélectionné par les boutons radio et rafraîchit l'affichage.
     */
    private class ResoudreHandler implements EventHandler<ActionEvent> {
        @Override
        public void handle(ActionEvent event) {
            if (groupe == null) {
                afficherMessage("Erreur : veuillez d'abord charger un fichier.", true);
                return;
            }

            Solveur solveur;
            if (radioOptimise.isSelected()) {
                solveur = new SolveurOptimise();
            } else if (radioApproximatif.isSelected()) {
                solveur = new SolveurApproximatif();
            } else {
                solveur = new SolveurNaif();
            }

            affectation = solveur.solve(groupe);
            mettreAJourAffichage();
            afficherMessage("Résolution terminée (coût : " + affectation.calculerCout() + ").", false);
        }
    }

    /**
     * Gestionnaire d'événement associé au bouton "Comparer les solutions".
     * Remplace la scène courante par le panneau ComparateurPane.
     */
    private class ComparerHandler implements EventHandler<ActionEvent> {
        @Override
        public void handle(ActionEvent event) {
            if (groupe == null) {
                afficherMessage("Erreur : veuillez d'abord charger un fichier.", true);
                return;
            }

            Scene scenePrincipale = stage.getScene();
            ComparateurPane panneauComparateur = new ComparateurPane(stage, scenePrincipale, groupe);
            Scene sceneComparateur = new Scene(panneauComparateur);
            stage.setScene(sceneComparateur);
            stage.sizeToScene();
            stage.show();
        }
    }

    /**
     * Gestionnaire d'événement associé au bouton "Sauvegarder".
     * Enregistre l'affectation courante dans le fichier indiqué dans champSauvegarde.
     */
    private class SauvegarderHandler implements EventHandler<ActionEvent> {
        @Override
        public void handle(ActionEvent event) {
            if (groupe == null || affectation == null) {
                afficherMessage("Erreur : aucune affectation à sauvegarder.", true);
                return;
            }

            String cheminSortie = champSauvegarde.getText().trim();
            try {
                EcriveurFichier.sauvegarderAffectation(cheminSortie, cheminFichierEntree, groupe, affectation);
                afficherMessage("Solution sauvegardée dans \"" + cheminSortie + "\".", false);
            } catch (SaisieInvalideException | IOException e) {
                afficherMessage(e.getMessage(), true);
            }
        }
    }
}