package main.java.voyage.model;

import main.java.voyage.exception.SaisieInvalideException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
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
 *   <li>ajouterPersonne : ajoute une nouvelle personne dans le groupe.</li>
 *   <li>ajouterChambre : ajoute une nouvelle chambre dans le groupe.</li>
 *   <li>getChambres : renvoie l'ensemble des noms de chambres du groupe.</li>
 *   <li>getPersonne : renvoie l'objet Personne correspondant à un nom donné.</li>
 * </ul>
 */
public class Groupe {
    private final Map<String, Personne> personnesParNom; // association entre le nom ("A", "B", ...) et l'objet Personne correspondant
    private final Map<Personne, Set<Personne>> grapheVoyage; // graphe non orienté des relations "ne s'aiment pas" représenté par une liste d'adjacence
    private final Set<String> chambres;

    /**
     * Constructeur par défaut créant un groupe vide (utilisé lors du chargement depuis un fichier).
     */
    public Groupe() {
        this.personnesParNom = new LinkedHashMap<>();
        this.grapheVoyage = new HashMap<>();
        this.chambres = new LinkedHashSet<>();
    }

    /**
     * Constructeur pour la Partie 1 créant automatiquement nbPersonnes participants (de A à Z)
     * et nbPersonnes chambres numérotées de 1 à nbPersonnes.
     *
     * @param nbPersonnes Le nombre de personnes (et de chambres) dans le groupe.
     */
    public Groupe(int nbPersonnes) {
        this();
        try {
            for (int i = 0; i < nbPersonnes; i++) {
                ajouterPersonne(String.valueOf((char) ('A' + i)));
                ajouterChambre(String.valueOf(i + 1));
            }
        } catch (SaisieInvalideException e) {
            throw new IllegalStateException("Erreur interne lors de l'initialisation du groupe.", e);
        }
    }

    /**
     * Ajoute une nouvelle personne au groupe et initialise son ensemble de conflits.
     *
     * @param nom Le nom alphanumérique de la personne à ajouter.
     * @throws SaisieInvalideException si une personne portant ce nom existe déjà dans le groupe.
     */
    public void ajouterPersonne(String nom) throws SaisieInvalideException {
        if (personnesParNom.containsKey(nom)) {
            throw new SaisieInvalideException("La personne \"" + nom + "\" existe déjà dans le groupe.");
        }
        Personne nouvellePersonne = new Personne(nom);
        this.personnesParNom.put(nom, nouvellePersonne);
        this.grapheVoyage.put(nouvellePersonne, new HashSet<>());
    }

    /**
     * Ajoute une nouvelle chambre disponible au groupe.
     *
     * @param nom Le nom alphanumérique de la chambre à ajouter.
     * @throws SaisieInvalideException si une chambre portant ce nom existe déjà dans le groupe.
     */
    public void ajouterChambre(String nom) throws SaisieInvalideException {
        if (chambres.contains(nom)) {
            throw new SaisieInvalideException("La chambre \"" + nom + "\" existe déjà dans le groupe.");
        }
        this.chambres.add(nom);
    }

    /**
     * Ajoute une relation de conflit ("ne s'aiment pas") entre deux personnes du groupe.
     * La relation étant symétrique, l'arête est ajoutée dans les deux sens dans le graphe.
     *
     * @param nom1 Le nom de la première personne.
     * @param nom2 Le nom de la seconde personne.
     * @throws SaisieInvalideException si l'une des personnes n'existe pas dans le groupe, si les deux noms désignent la même personne ou si la relation existe déjà.
     */
    public void ajouterRelationConflit(String nom1, String nom2) throws SaisieInvalideException {
        // On récupère les objets Personne à partir de leur nom
        Personne p1 = personnesParNom.get(nom1);
        Personne p2 = personnesParNom.get(nom2);

        // Gestion des erreurs : cas où au moins l'une des deux personnes n'existe pas dans le groupe
        if (p1 == null) {
            throw new SaisieInvalideException("La personne \"" + nom1 + "\" n'existe pas dans le groupe.");
        }
        if (p2 == null) {
            throw new SaisieInvalideException("La personne \"" + nom2 + "\" n'existe pas dans le groupe.");
        }

        // Gestion des erreurs : cas où l'utilisateur essaie d'ajouter un conflit entre une personne et elle-même
        if (p1.equals(p2)) {
            throw new SaisieInvalideException("Impossible d'ajouter un conflit : la même personne (\"" + nom1 + "\") a été donnée deux fois.");
        }

        // Gestion des erreurs : cas où la relation de conflit existe déjà
        if (this.grapheVoyage.get(p1).contains(p2)) {
            throw new SaisieInvalideException("La relation de conflit entre \"" + nom1 + "\" et \"" + nom2 + "\" existe déjà.");
        }

        // La relation "ne s'aiment pas" est symétrique (graphe non orienté) :
        // on ajoute donc chaque personne dans les voisins de conflit de l'autre
        this.grapheVoyage.get(p1).add(p2);
        this.grapheVoyage.get(p2).add(p1);
    }

    /**
     * Définit la liste de préférences d'une personne du groupe en lui déléguant la validation et l'enregistrement.
     *
     * @param nom         Le nom de la personne concernée.
     * @param preferences La liste ordonnée des noms de chambres souhaités.
     * @throws SaisieInvalideException si la personne n'existe pas ou si la liste de préférences est invalide (taille incorrecte, doublons ou chambres inexistantes).
     */
    public void definirPreferences(String nom, List<String> preferences) throws SaisieInvalideException {
        // On recherche la personne correspondante à partir de son nom
        Personne p = personnesParNom.get(nom);

        // Si la personne existe bien dans le groupe, on lui délègue la vérification et l'enregistrement des préférences
        if (p != null) {
            p.definirPreferences(preferences, this.chambres);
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
            if (!p.aDesPreferencesCompletes(this.chambres.size())) {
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
            throw new IllegalArgumentException("Cette personne n'est pas dans le groupe.");
        }

        // On renvoie une copie du Set afin d'empêcher toute modification directe du graphe interne depuis l'extérieur
        return new HashSet<>(grapheVoyage.get(personne));
    }

    /**
     * Retourne la liste de toutes les personnes du groupe dans leur ordre d'ajout.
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
        return this.chambres.size();
    }

    /**
     * Retourne une copie de l'ensemble des chambres du groupe dans leur ordre d'ajout.
     *
     * @return L'ensemble des noms de chambres.
     */
    public Set<String> getChambres() {
        return new LinkedHashSet<>(this.chambres);
    }

    /**
     * Recherche et retourne une personne du groupe à partir de son nom.
     *
     * @param nom Le nom de la personne recherchée.
     * @return L'objet Personne correspondant, ou null si elle n'existe pas.
     */
    public Personne getPersonne(String nom) {
        return this.personnesParNom.get(nom);
    }
}