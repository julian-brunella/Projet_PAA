package main.java.voyage.gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/**
 * Point d'entrée de l'interface graphique JavaFX pour le problème d'affectation de chambres.
 *
 * Liste des méthodes :
 * <ul>
 *   <li>start : crée la fenêtre principale, y place le panneau VoyagePane et l'affiche.</li>
 *   <li>main : lance l'application JavaFX.</li>
 * </ul>
 */
public class InterfaceGraphique extends Application {

    /**
     * Constructeur par défaut de InterfaceGraphique.
     */
    public InterfaceGraphique() {
    }

    /**
     * Initialise et affiche la fenêtre principale de l'application.
     *
     * @param stage La fenêtre principale créée par JavaFX.
     */
    @Override
    public void start(Stage stage) {
        stage.setTitle("Affectation de chambres");
        Pane myPane = new VoyagePane(stage);
        Scene scene = new Scene(myPane);
        stage.setScene(scene);
        stage.sizeToScene();
        stage.show();
    }

    /**
     * Lance l'interface graphique JavaFX.
     *
     * @param args Arguments éventuels de la ligne de commande.
     */
    public static void main(String[] args) {
        launch(args);
    }
}