package main.java.voyage.model;

import main.java.voyage.exception.SaisieInvalideException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Représente le groupe de participants au voyage : contient le nombre de chambres ainsi que le graphe non orienté des relations entre les personnes.
 * Dans ce graphe, les sommets représentent les personnes et les arêtes représentent les relations "ne s'aiment pas".
 *
 * Liste des méthodes :
 * <ul>
 *   <li>ajouterRelationConflit : crée une arête entre deux personnes pour indiquer qu'elles ne s'aiment pas.</li>
 *   <li>definirPreferences : délègue l'ajout d'une liste de préférences à la personne correspondante, après avoir vérifié son existence.</li>
 *   <li>obtenirPersonnesSansPreferencesValides : parcourt le groupe et renvoie la liste des personnes ayant une liste incomplète.</li>
 *   <li>getVoisinsConflit : renvoie l'ensemble des personnes qu'une personne donnée n'aime pas.</li>
 *   <li>getPersonnes : renvoie la liste de toutes les personnes du groupe.</li>
 *   <li>getNbChambres : renvoie le nombre total de chambres (égal au nombre de personnes).</li>
 * </ul>
 */
public class Groupe {
    private final int nbPersonnes; // représente le nombre de personnes (et donc de chambres) dans le voyage
    private final Map<String, Personne> personnesParNom; // association entre le nom ("A", "B", ...) et l'objet Personne correspondant
    private final Map<Personne, Set<Personne>> grapheVoyage; // graphe non orienté des relations "ne s'aiment pas" représenté par une liste d'adjacence

    /**
     * Constructeur de Groupe.
     * Initialise automatiquement les participants nommés de "A" à la n-ième lettre de l'alphabet, sans conflit au départ.
     *
     * @param nbPersonnes Le nombre total de personnes (et de chambres) dans le groupe.
     */
    public Groupe(int nbPersonnes) {
        this.nbPersonnes = nbPersonnes;
        this.personnesParNom = new LinkedHashMap<>(); // LinkedHashMap pour conserver l'ordre d'insertion "A", "B", "C", ...
        this.grapheVoyage = new HashMap<>();

        // On crée automatiquement les nbPersonnes du groupe nommées avec les lettres de l'alphabet dans l'ordre
        for (int i = 0; i < nbPersonnes; i++) {
            String nom = String.valueOf((char) ('A' + i));
            Personne nouvellePersonne = new Personne(nom); // Création de la personne
            this.personnesParNom.put(nom, nouvellePersonne); // On l'ajoute dans l'association Nom / Personne
            this.grapheVoyage.put(nouvellePersonne, new HashSet<>()); // On l'ajoute dans le graphe, avec au départ aucune relation de conflit
        }
    }

    /**
     * Ajoute une relation de conflit ("ne s'aiment pas") entre deux personnes du groupe.
     * La relation étant symétrique, l'arête est ajoutée dans les deux sens dans le graphe.
     *
     * @param nom1 Le nom de la première personne.
     * @param nom2 Le nom de la seconde personne.
     * @throws IllegalArgumentException si l'une des personnes n'existe pas dans le groupe ou si les deux noms désignent la même personne.
     */
    public void ajouterRelationConflit(String nom1, String nom2) {
        // On récupère les objets Personne à partir de leur nom
        Personne p1 = personnesParNom.get(nom1);
        Personne p2 = personnesParNom.get(nom2);

        // Gestion des erreurs : cas où au moins l'une des deux personnes n'existe pas dans le groupe
        if (p1 == null || p2 == null) {
            // On lève l'Exception IllegalArgumentException
            throw new IllegalArgumentException("Aucune personne avec le nom donné");
        }

        // Gestion des erreurs : cas où l'utilisateur essaie d'ajouter un conflit entre une personne et elle-même
        if (p1.equals(p2)) {
            // On lève l'Exception IllegalArgumentException
            throw new IllegalArgumentException("La même personne a été donnée");
        }

        // La relation "ne s'aiment pas" est symétrique (graphe non orienté) :
        // on ajoute donc chaque personne dans les voisins de conflit de l'autre
        this.grapheVoyage.get(p1).add(p2);
        this.grapheVoyage.get(p2).add(p1);
    }

    /**
     * Définit la liste de préférences d'une personne du groupe en lui déléguant la validation et l'enregistrement.
     *
     * @param nom Le nom de la personne concernée.
     * @param preferences La liste ordonnée des numéros de chambres souhaités.
     * @throws SaisieInvalideException si la personne n'existe pas ou si la liste de préférences est invalide (taille incorrecte, doublons ou numéros hors bornes).
     */
    public void definirPreferences(String nom, ArrayList<Integer> preferences) throws SaisieInvalideException {
        // On recherche la personne correspondante à partir de son nom
        Personne p = personnesParNom.get(nom);

        // Si la personne existe bien dans le groupe, on lui délègue la vérification et l'enregistrement des préférences
        if (p != null) {
            p.definirPreferences(preferences, this.nbPersonnes);
        } else {
            throw new SaisieInvalideException("La personne \"" + nom + "\" n'existe pas dans le groupe.");
        }
    }

    /**
     * Recherche les personnes du groupe qui n'ont pas encore défini une liste de préférences complète.
     * Utile avant de quitter le menu de configuration pour signaler les oublis à l'utilisateur.
     *
     * @return La liste des personnes dont les préférences sont absentes ou incomplètes.
     */
    public ArrayList<Personne> obtenirPersonnesSansPreferencesValides() {
        ArrayList<Personne> personnesIncompletes = new ArrayList<>();

        // On vérifie pour chaque personne du groupe si sa liste de préférences contient bien toutes les chambres
        for (Personne p : personnesParNom.values()) {
            if (!p.aDesPreferencesCompletes(this.nbPersonnes)) {
                personnesIncompletes.add(p);
            }
        }
        return personnesIncompletes;
    }

    /**
     * Retourne l'ensemble des personnes en conflit avec la personne donnée.
     * Renvoie une copie de l'ensemble pour respecter le principe d'encapsulation.
     *
     * @param personne La personne dont on veut connaître les voisins de conflit.
     * @return Un ensemble contenant les personnes qu'elle n'aime pas.
     * @throws IllegalArgumentException si la personne passée en paramètre n'appartient pas au groupe.
     */
    public Set<Personne> getVoisinsConflit(Personne personne) {
        // Gestion des erreurs : cas où la personne n'est pas présente dans le graphe du groupe
        if (!grapheVoyage.containsKey(personne)) {
            // On lève l'Exception IllegalArgumentException
            throw new IllegalArgumentException("Cette personne n'est pas dans le groupe");
        }

        // On renvoie une copie du Set afin d'empêcher toute modification directe du graphe interne depuis l'extérieur
        return new HashSet<>(grapheVoyage.get(personne));
    }

    /**
     * Retourne la liste de toutes les personnes du groupe dans l'ordre alphabétique.
     * Renvoie une copie de la liste pour respecter le principe d'encapsulation.
     *
     * @return La liste des participants du groupe.
     */
    public ArrayList<Personne> getPersonnes() {
        return new ArrayList<>(personnesParNom.values());
    }

    /**
     * Retourne le nombre total de chambres du voyage (égal au nombre de personnes dans le groupe).
     *
     * @return Le nombre de chambres.
     */
    public int getNbChambres() {
        return this.nbPersonnes;
    }
}