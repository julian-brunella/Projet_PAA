package main.java.voyage.io;

import main.java.voyage.exception.FormatFichierException;
import main.java.voyage.exception.SaisieInvalideException;
import main.java.voyage.model.Groupe;
import main.java.voyage.model.Personne;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Permet de lire un fichier texte décrivant un groupe et de vérifier qu'il respecte strictement le format et les règles de cohérence du projet.
 */
public class LecteurFichier {
    // Ordre des sections exigé dans le projet
    private static final int ETAPE_PERSONNE = 1;
    private static final int ETAPE_CHAMBRE = 2;
    private static final int ETAPE_DETESTE = 3;
    private static final int ETAPE_PREFERENCES = 4;

    /**
     * Constructeur privé empêchant l'instanciation de la classe utilitaire LecteurFichier.
     */
    private LecteurFichier() {
    }

    /**
     * Lit le fichier texte spécifié, vérifie sa syntaxe ainsi que sa cohérence globale,
     * et construit l'objet Groupe correspondant.
     *
     * @param cheminFichier Le chemin vers le fichier texte à lire.
     * @return Le groupe construit et validé.
     * @throws IOException            Si le fichier n'existe pas, est un dossier ou est illisible.
     * @throws FormatFichierException Si le fichier ne respecte pas la syntaxe, l'ordre des sections ou les règles de cohérence.
     */
    public static Groupe lireGroupe(String cheminFichier) throws IOException, FormatFichierException {
        File fichier = new File(cheminFichier);
        if (!fichier.exists() || !fichier.isFile()) {
            throw new IOException("Le fichier " + cheminFichier + " est introuvable.");
        }
        Groupe groupe = new Groupe();
        int etape = ETAPE_PERSONNE;
        int numLigne = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(fichier))) {
            String ligne;
            // Des tests pour s'assurer que le fichier est conforme aux critères
            while ((ligne = br.readLine()) != null) {
                numLigne++;
                ligne = ligne.trim();

                if (ligne.isEmpty()) {
                    continue;
                }

                if (!ligne.endsWith(".")) {
                    throw new FormatFichierException(numLigne, "Il manque un point à la fin de la ligne.");
                }

                // On enlève le point
                String sansPoint = ligne.substring(0, ligne.length() - 1).trim();

                // Vérification des parenthèses
                int indexOuvrante = sansPoint.indexOf('(');
                int indexFermante = sansPoint.lastIndexOf(')');
                if (indexOuvrante == -1 || indexFermante == -1 || indexFermante != sansPoint.length() - 1 || indexOuvrante > indexFermante) {
                    throw new FormatFichierException(numLigne, "Parenthèses mal placées dans le fichier.");
                }

                String motCle = sansPoint.substring(0, indexOuvrante).trim();
                String contenu = sansPoint.substring(indexOuvrante + 1, indexFermante).trim();

                if (contenu.isEmpty()) {
                    throw new FormatFichierException(numLigne, "Erreur, aucun paramètre donné.");
                }
                if (contenu.startsWith(",") || contenu.endsWith(",")) {
                    throw new FormatFichierException(numLigne, "Paramètres ou virgule en trop dans le fichier.");
                }

                // Découpage de la ligne pour s'occuper un par un des paramètres
                String[] brutArgs = contenu.split(",");
                String[] args = new String[brutArgs.length];

                for (int i = 0; i < brutArgs.length; i++) {
                    String arg = brutArgs[i].trim();
                    if (arg.isEmpty()) {
                        throw new FormatFichierException(numLigne, "Paramètre vide entre deux virgules.");
                    }
                    if (!arg.matches("[a-zA-Z0-9]+")) {
                        throw new FormatFichierException(numLigne, "Le nom \"" + arg + "\" est invalide (seules les lettres et les chiffres sont autorisés).");
                    }
                    args[i] = arg;
                }

                // Vérification de l'ordre des sections
                switch (motCle) {
                    case "personne":
                        if (etape != ETAPE_PERSONNE) {
                            throw new FormatFichierException(numLigne, "Mauvais endroit pour déclarer les personnes.");
                        }
                        traiterPersonne(groupe, args, numLigne);
                        break;

                    case "chambre":
                        if (etape == ETAPE_PERSONNE) {
                            if (groupe.getPersonnes().isEmpty()) {
                                throw new FormatFichierException(numLigne, "Vous devez définir au moins une personne avant de définir les chambres.");
                            }
                            etape = ETAPE_CHAMBRE;
                        } else if (etape != ETAPE_CHAMBRE) {
                            throw new FormatFichierException(numLigne, "Mauvais endroit pour déclarer les chambres.");
                        }
                        traiterChambre(groupe, args, numLigne);
                        break;

                    case "deteste":
                        if (etape == ETAPE_CHAMBRE) {
                            if (groupe.getPersonnes().size() != groupe.getNbChambres()) {
                                throw new FormatFichierException(numLigne, "Le nombre de chambres (" + groupe.getNbChambres() + ") doit être égal au nombre de personnes (" + groupe.getPersonnes().size() + ").");
                            }
                            etape = ETAPE_DETESTE;
                        } else if (etape != ETAPE_DETESTE) {
                            throw new FormatFichierException(numLigne, "Mauvais endroit pour déclarer les relations deteste.");
                        }
                        traiterDeteste(groupe, args, numLigne);
                        break;

                    case "preferences":
                        if (etape == ETAPE_CHAMBRE) {
                            if (groupe.getPersonnes().size() != groupe.getNbChambres()) {
                                throw new FormatFichierException(numLigne, "Le nombre de chambres (" + groupe.getNbChambres() + ") doit être égal au nombre de personnes (" + groupe.getPersonnes().size() + ").");
                            }
                            etape = ETAPE_PREFERENCES;
                        } else if (etape == ETAPE_DETESTE) {
                            etape = ETAPE_PREFERENCES;
                        } else if (etape != ETAPE_PREFERENCES) {
                            throw new FormatFichierException(numLigne, "Mauvais endroit pour déclarer les relations preferences.");
                        }
                        traiterPreferences(groupe, args, numLigne);
                        break;

                    default:
                        if (motCle.isEmpty()) {
                            throw new FormatFichierException(numLigne, "Mot-clé manquant avant la parenthèse ouvrante.");
                        }
                        throw new FormatFichierException(numLigne, "Mot-clé \"" + motCle + "\" inconnu.");
                }
            }
        }
        validerCoherenceGlobale(groupe);
        return groupe;
    }

    /**
     * Valide et ajoute une personne déclarée par une instruction {@code personne(...)}.
     *
     * @param groupe   Le groupe en cours de construction.
     * @param args     Les arguments extraits de la ligne (un seul nom attendu).
     * @param numLigne Le numéro de la ligne courante dans le fichier.
     * @throws FormatFichierException Si le nombre d'arguments est incorrect ou si la personne existe déjà.
     */
    private static void traiterPersonne(Groupe groupe, String[] args, int numLigne) throws FormatFichierException {
        if (args.length != 1) {
            throw new FormatFichierException(numLigne, "Personne attend un seul paramètre.");
        }
        if (groupe.getPersonne(args[0]) != null) {
            throw new FormatFichierException(numLigne, "La personne " + args[0] + " a déjà été définie.");
        }
        try {
            groupe.ajouterPersonne(args[0]);
        } catch (SaisieInvalideException e) {
            throw new FormatFichierException(numLigne, e.getMessage());
        }
    }

    /**
     * Valide et ajoute une chambre déclarée par une instruction {@code chambre(...)}.
     *
     * @param groupe   Le groupe en cours de construction.
     * @param args     Les arguments extraits de la ligne (un seul nom de chambre attendu).
     * @param numLigne Le numéro de la ligne courante dans le fichier.
     * @throws FormatFichierException Si le nombre d'arguments est incorrect ou si la chambre existe déjà.
     */
    private static void traiterChambre(Groupe groupe, String[] args, int numLigne) throws FormatFichierException {
        if (args.length != 1) {
            throw new FormatFichierException(numLigne, "Chambre attend un seul paramètre.");
        }
        if (groupe.getChambres().contains(args[0])) {
            throw new FormatFichierException(numLigne, "La chambre " + args[0] + " a déjà été définie.");
        }
        try {
            groupe.ajouterChambre(args[0]);
        } catch (SaisieInvalideException e) {
            throw new FormatFichierException(numLigne, e.getMessage());
        }
    }

    /**
     * Valide et ajoute une relation de conflit symétrique déclarée par {@code deteste(...)}.
     *
     * @param groupe   Le groupe en cours de construction.
     * @param args     Les arguments extraits de la ligne (deux noms de personnes distinctes attendus).
     * @param numLigne Le numéro de la ligne courante dans le fichier.
     * @throws FormatFichierException Si le nombre d'arguments est incorrect, si une personne est inconnue,
     *                                si les deux personnes sont identiques ou si la relation existe déjà.
     */
    private static void traiterDeteste(Groupe groupe, String[] args, int numLigne) throws FormatFichierException {
        if (args.length != 2) {
            throw new FormatFichierException(numLigne, "Deteste attend deux paramètres.");
        }

        Personne p1 = groupe.getPersonne(args[0]);
        Personne p2 = groupe.getPersonne(args[1]);

        if (p1 == null) {
            throw new FormatFichierException(numLigne, "La personne " + args[0] + " n'existe pas.");
        }
        if (p2 == null) {
            throw new FormatFichierException(numLigne, "La personne " + args[1] + " n'existe pas.");
        }
        if (p1.equals(p2)) {
            throw new FormatFichierException(numLigne, "Les deux personnes données sont les mêmes.");
        }
        if (groupe.getVoisinsConflit(p1).contains(p2)) {
            throw new FormatFichierException(numLigne, "La relation entre " + args[0] + " et " + args[1] + " est déjà définie.");
        }

        try {
            groupe.ajouterRelationConflit(args[0], args[1]);
        } catch (SaisieInvalideException e) {
            throw new FormatFichierException(numLigne, e.getMessage());
        }
    }

    /**
     * Valide et enregistre la liste ordonnée des préférences d'une personne déclarée par {@code preferences(...)}.
     *
     * @param groupe   Le groupe en cours de construction.
     * @param args     Les arguments extraits de la ligne (la personne suivie de l'ensemble des chambres).
     * @param numLigne Le numéro de la ligne courante dans le fichier.
     * @throws FormatFichierException Si le nombre de paramètres est incorrect, si la personne n'existe pas,
     *                                si ses préférences ont déjà été définies ou si une chambre est invalide/en double.
     */
    private static void traiterPreferences(Groupe groupe, String[] args, int numLigne) throws FormatFichierException {
        int nbChambres = groupe.getNbChambres();
        if (args.length != nbChambres + 1) {
            throw new FormatFichierException(numLigne, "Nombre de paramètres incorrect : " + args.length + " au lieu de " + (nbChambres + 1) + ".");
        }

        String nomPersonne = args[0];
        Personne p = groupe.getPersonne(nomPersonne);
        if (p == null) {
            throw new FormatFichierException(numLigne, "La personne \"" + nomPersonne + "\" n'existe pas.");
        }
        if (p.aDesPreferencesCompletes(nbChambres)) {
            throw new FormatFichierException(numLigne, "Les préférences de \"" + nomPersonne + "\" ont déjà été définies.");
        }

        List<String> prefs = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            prefs.add(args[i]);
        }

        try {
            groupe.definirPreferences(nomPersonne, prefs);
        } catch (SaisieInvalideException e) {
            throw new FormatFichierException(numLigne, e.getMessage());
        }
    }

    /**
     * Vérifie la cohérence globale du groupe une fois la lecture du fichier terminée : présence d'au moins une personne, égalité entre le nombre de personnes et de chambres, et définition complète des préférences pour chaque participant.
     *
     * @param groupe Le groupe construit à vérifier.
     * @throws FormatFichierException Si une incohérence globale est détectée (avec un numéro de ligne à -1).
     */
    private static void validerCoherenceGlobale(Groupe groupe) throws FormatFichierException {
        int nbPersonnes = groupe.getPersonnes().size();
        int nbChambres = groupe.getNbChambres();

        if (nbPersonnes == 0) {
            throw new FormatFichierException(-1, "Le fichier ne contient personne.");
        }
        if (nbPersonnes != nbChambres) {
            throw new FormatFichierException(-1, "Le nombre de personnes n'est pas le même que le nombre de chambres.");
        }

        ArrayList<Personne> sansPrefs = groupe.obtenirPersonnesSansPreferencesValides();
        if (!sansPrefs.isEmpty()) {
            StringBuilder noms = new StringBuilder();

            for (int i = 0; i < sansPrefs.size(); i++) {
                noms.append(sansPrefs.get(i).getNom());
                if (i < sansPrefs.size() - 1) {
                    noms.append(", ");
                }
            }
            throw new FormatFichierException(-1, "Préférences manquantes pour : " + noms + ".");
        }
    }
}