package main.java.voyage.ui;

import main.java.voyage.exception.SaisieInvalideException;
import main.java.voyage.model.Affectation;
import main.java.voyage.model.Personne;
import main.java.voyage.model.Groupe;
import main.java.voyage.solver.SolveurNaif;
import main.java.voyage.solver.Solveur;
import main.java.voyage.io.EcriveurFichier;
import main.java.voyage.solver.SolveurOptimise;

import java.util.ArrayList;
import java.util.Scanner;
import java.util.List;
import java.io.IOException;

/**
 * Interface en ligne de commande depuis le terminal permettant à l'utilisateur de :
 * <ul>
 *   <li>Configurer manuellement un groupe (participants, relations et préférences) et modifier les affectations (Partie 1).</li>
 *   <li>Afficher l'affectation d'un groupe chargé depuis un fichier texte, lancer la résolution automatique et sauvegarder la solution (Partie 2).</li>
 * </ul>
 */

public class InterfaceTextuelle {
    private final Scanner scanner;
    private Groupe groupe;
    private Affectation affectation;
    private String cheminFichierEntree;

    /**
     * Constructeur de l'interface textuelle.
     * Initialise le lecteur d'entrée standard pour récupérer les saisies de l'utilisateur dans le terminal.
     */
    public InterfaceTextuelle() {
        this.scanner = new Scanner(System.in);
    }



    /**
     * Lance l'interface textuelle sur le terminal
     */
    public void demarrer() {
        //Message de début
        System.out.println("Organisation des chambres pour le voyage");
        int nbPersonnes = demanderNombrePersonnes();
        this.groupe = new Groupe(nbPersonnes);
        System.out.println("Groupe créé avec " + nbPersonnes + " participants de A à " + (char) ('A' + nbPersonnes - 1) + " et " + nbPersonnes + " chambres.");

        //Menu de configuration pour initialiser le groupe
        executerMenuConfiguration();

        //Solution naïve
        Solveur solveur = new SolveurNaif();
        this.affectation = solveur.solve(this.groupe);
        System.out.println(" Solution initiale proposée");
        afficherAffectationCourante();

        //Menu des affectations
        executerMenuAffectation();
        scanner.close();
    }

    /**
     * Lance l'interface textuelle pour la Partie 2 à partir d'un groupe déjà chargé depuis un fichier.
     *
     * @param groupe              Le groupe validé et construit depuis le fichier texte.
     * @param cheminFichierEntree Le chemin du fichier d'origine (pour éviter de l'écraser à la sauvegarde).
     */
    public void demarrerPartie2(Groupe groupe, String cheminFichierEntree) {
        this.groupe = groupe;
        this.cheminFichierEntree = cheminFichierEntree;

        // Création d'une première affectation pour que les options 1 et 3 fonctionnent immédiatement
        Solveur solveurInitial = new SolveurNaif();
        this.affectation = solveurInitial.solve(this.groupe);

        System.out.println("Fichier chargé avec succès (" + groupe.getPersonnes().size() + " personnes et " + groupe.getNbChambres() + " chambres).");

        executerMenuPartie2();
        scanner.close();
    }

    /**
     * Demande à l'utilisateur le nombre de personne dans le groupe
     *
     * @return le nombre de personnes
     */
    private int demanderNombrePersonnes() {
        int n = 0;
        while (n < 1 || n > 26) {
            System.out.println("Entrez le nombre de personnes dans le groupe (entre 1 et 26) : ");
            String saisie = scanner.nextLine().trim();
            try {
                n = Integer.parseInt(saisie);
                if (n < 1 || n > 26) {
                    System.out.println("Erreur : le nombre de personnes doit être compris entre 1 et 26");
                }
            } catch (NumberFormatException e) {
                System.out.println("Erreur, entrez un nombre entier valide.");
            }
        }
        return n;
    }

    /**
     * Menu pour ajouter des préférences et des relations
     * Vérifie également que les participants possède une liste de préférences complete
     */
    private void executerMenuConfiguration() {
        boolean configurationTerminee = false;
        while (!configurationTerminee) {
            System.out.println("\n Menu de configuration du groupe");
            System.out.println("1) ajouter une relation entre deux personnes");
            System.out.println("2) ajouter les préférences d'une personne");
            System.out.println("3) terminer");
            System.out.print("Vous choisissez : ");

            String choix = scanner.nextLine().trim();

            if ("1".equals(choix)) {
                gererAjoutRelation();
            } else if ("2".equals(choix)) {
                gererAjoutPreferences();
            } else if ("3".equals(choix)) {
                configurationTerminee = verifierFinConfiguration();
            } else {
                System.out.println("Veuillez choisir une des 3 options.");
            }
        }
    }

    /**
     * Ajoute une relation "ne s'aiment pas" entre 2 personnes
     */
    private void gererAjoutRelation() {
        System.out.println("Veuillez entrer les noms des 2 personnes en conflit: (séparés par un espace (ex: A B))");
        String ligne = scanner.nextLine().trim();
        String[] tokens = ligne.split("\\s+");

        if (tokens.length != 2) {
            System.out.println("Erreur, assurez-vous de bien écrire la relation.");
            return;
        }
        String nom1 = tokens[0].toUpperCase();
        String nom2 = tokens[1].toUpperCase();

        try {
            groupe.ajouterRelationConflit(nom1, nom2);
            System.out.println("Relation de conflit ajoutée (" + nom1 + " et " + nom2 + ").");
        } catch (SaisieInvalideException e) {
            System.out.println("Erreur: " + e.getMessage());
        }
    }

    /**
     * Modifie les préférences d'une personne
     */
    private void gererAjoutPreferences() {
        System.out.println("Entrez le nom de la personne suivi de ses préférences ex: (A 1 2 3): ");
        String ligne = scanner.nextLine().trim();
        String[] tokens = ligne.split("\\s+");

        if (tokens.length < 2) {
            System.out.println("Erreur, assurez-vous d'avoir écrit comme dans l'exemple montré.");
            return;
        }
        String nom = tokens[0].toUpperCase();
        List<String> preferences = new ArrayList<>();

        for (int i = 1; i < tokens.length; i++) {
            preferences.add(tokens[i]);
        }

        try {
            groupe.definirPreferences(nom, preferences);
            System.out.println("Préférences enregistrées pour " + nom + ".");
        } catch (SaisieInvalideException e) {
            System.out.println("Erreur, " + e.getMessage());
        }
    }

    /**
     * Vérifie que toutes les personnes du groupe ont une liste de préférences complètes
     * Affiche le nom des personnes pour lesquelles ce n'est pas le cas
     *
     * @return false si au moins une personne n'a pas de liste complète true sinon
     */
    private boolean verifierFinConfiguration() {
        ArrayList<Personne> personnesIncompletes = groupe.obtenirPersonnesSansPreferencesValides();

        if (!personnesIncompletes.isEmpty()) {
            StringBuilder noms = new StringBuilder();
            for (int i = 0; i < personnesIncompletes.size(); i++) {
                noms.append(personnesIncompletes.get(i).getNom());
                if (i < personnesIncompletes.size() - 1) {
                    noms.append(", ");
                }
            }
            System.out.println("Préférences incomplètes pour " + noms);
            return false;
        }
        System.out.println("Aucune anomalie dans le groupe!");
        return true;
    }

    /**
     * Second menu pour échanger et afficher les chambres des personnes
     */
    private void executerMenuAffectation() {
        boolean termine = false;

        while (!termine) {
            System.out.println("\n Menu de gestion de l'affectation");
            System.out.println("1) échanger les chambres de 2 personnes");
            System.out.println("2) afficher le nombre de personnes jalouses");
            System.out.println("3) terminer");
            System.out.print("Vous choisissez: ");

            String choix = scanner.nextLine().trim();

            if ("1".equals(choix)) {
                gererEchangeChambres();
                afficherAffectationCourante();
            } else if ("2".equals(choix)) {
                int cout = affectation.calculerCout();
                System.out.println("Nombre de personnes jalouses: " + cout + ".");
                afficherAffectationCourante();
            } else if ("3".equals(choix)) {
                System.out.println("Fin du programme.");
                termine = true;
            } else {
                System.out.println("Choisissez un nombre parmi les propositions.");
            }
        }
    }

    /**
     * Echange les chambres de 2 personnes
     */
    private void gererEchangeChambres() {
        System.out.println("Entrez les noms des deux personnes à échanger séparés par un espace (ex: A B): ");
        String ligne = scanner.nextLine().trim();
        String[] tokens = ligne.split("\\s+");

        if (tokens.length != 2) {
            System.out.println("Erreur, veuillez entrez les 2 personnes comme dans l'exemple.");
            return;
        }
        String nom1 = tokens[0].toUpperCase();
        String nom2 = tokens[1].toUpperCase();

        try {
            affectation.echangerChambres(nom1, nom2);
            System.out.println("Echange correctement effectué entre " + nom1 + " et " + nom2 + "!");
        } catch (SaisieInvalideException e) {
            System.out.println("Erreur, " + e.getMessage());
        }
    }

    /**
     * Affiche l'attribution des chambres
     */
    private void afficherAffectationCourante() {
        System.out.println("Affectation :");
        System.out.println(affectation);
    }

    /**
     * Menu principal de la Partie 2 proposant exactement les 4 options demandées.
     */
    private void executerMenuPartie2() {
        boolean termine = false;

        while (!termine) {
            System.out.println("\nMenu principal");
            System.out.println("1) afficher l'affectation actuelle");
            System.out.println("2) résolution automatique");
            System.out.println("3) sauvegarder la solution actuelle");
            System.out.println("4) fin");
            System.out.print("Votre choix : ");

            String saisie = scanner.nextLine().trim();
            try {
                int choix = Integer.parseInt(saisie);

                switch (choix) {
                    case 1:
                        afficherAffectationCourante();
                        System.out.println("Coût de l'affectation (nombre de personnes jalouses) : " + affectation.calculerCout());
                        break;
                    case 2:
                        gererResolutionAutomatique();
                        break;
                    case 3:
                        gererSauvegarde();
                        break;
                    case 4:
                        System.out.println("Fin du programme.");
                        termine = true;
                        break;
                    default:
                        System.out.println("Erreur : veuillez choisir un nombre entre 1 et 4.");
                        break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Erreur : \"" + saisie + "\" n'est pas un nombre entier valide. Veuillez entrer un entier entre 1 et 4.");
            }
        }
    }


    /**
     * Lance la résolution automatique pour chercher une meilleure affectation et affiche son coût.
     */
    private void gererResolutionAutomatique() {
        Solveur solveur = new SolveurOptimise();
        Affectation nouvelleAffectation = solveur.solve(this.groupe);
        if (nouvelleAffectation.calculerCout() <= this.affectation.calculerCout()) {
            this.affectation = nouvelleAffectation;
        }
        System.out.println("Résolution automatique terminée.");
        System.out.println("Coût de la solution proposée : " + this.affectation.calculerCout());
    }

    /**
     * Demande le chemin d'un fichier de sortie et y enregistre l'affectation actuelle.
     */
    private void gererSauvegarde() {
        System.out.print("Entrez le nom (ou le chemin) du fichier de sauvegarde : ");
        String cheminSortie = scanner.nextLine().trim();

        try {
            EcriveurFichier.sauvegarderAffectation(cheminSortie, this.cheminFichierEntree, this.groupe, this.affectation);
            System.out.println("Solution sauvegardée avec succès dans \"" + cheminSortie + "\".");
        } catch (SaisieInvalideException | IOException e) {
            System.out.println(e.getMessage());
        }
    }
}