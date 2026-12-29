package main.java.voyage.model;


import main.java.voyage.exception.SaisieInvalideException;

import java.util.Map;
import java.util.HashMap;
import java.util.Set;


/**
 * Représente une solution au problème : l'affectation d'une chambre à chaque participant.
 * Cette classe permet de simuler la répartition, de modifier les attributions et de calculer le coût (c'est-à-dire le nombre de personnes jalouses).
 * <p>
 * Liste des méthodes :
 * <ul>
 *   <li> attribuerChambre : Associe une chambre spécifique à une personne.</li>
 *   <li> echangerChambres : Permute les chambres actuellement attribuées à deux personnes distinctes.</li>
 *   <li> estJalouse : Vérifie si une personne donnée est jalouse d'un de ses voisins de conflit.</li>
 *   <li> calculerCout : Compte le nombre total de personnes jalouses (le coût de l'affectation).</li>
 *   <li> toString : Génère la représentation textuelle de l'affectation sous le format "A:2", "B:1", "C:3"...</li>
 *   <li> getChambre : Renvoie le nom de la chambre attribuée à une personne donnée.</li>
 * </ul>
 */
public class Affectation {
    private final Groupe groupe; // Objet de la classe Groupe, pour accéder aux personnes et au graphe des conflits
    private final Map<Personne, String> attribution; // Associe chaque personne à sa chambre

    /**
     * Constructeur d'une Affectation.
     *
     * @param groupe L'instance du groupe de personnes pour cette affectation.
     */
    public Affectation(Groupe groupe) {
        this.groupe = groupe;
        this.attribution = new HashMap<>();
    }

    /**
     * Constructeur de copie créant une nouvelle affectation indépendante à partir d'une affectation existante.
     *
     * @param autre L'affectation à copier.
     */
    public Affectation(Affectation autre) {
        this.groupe = autre.groupe;
        this.attribution = new HashMap<>(autre.attribution);
    }

    /**
     * Attribue une chambre à une personne.
     *
     * @param personne Le participant à qui on va attribuer la chambre.
     * @param chambre  Le nom de la chambre.
     */
    public void attribuerChambre(Personne personne, String chambre) {
        this.attribution.put(personne, chambre);
    }


    /**
     * Échange les chambres de deux personnes spécifiées par leur nom.
     *
     * @param nom1 Le nom de la première personne.
     * @param nom2 Le nom de la seconde personne.
     * @throws SaisieInvalideException Si l'une des personnes n'existe pas, si les deux noms sont identiques ou si l'une n'a pas de chambre.
     */
    public void echangerChambres(String nom1, String nom2) throws SaisieInvalideException {
        // On cherche les personnes
        Personne p1 = groupe.getPersonne(nom1);
        Personne p2 = groupe.getPersonne(nom2);

        // Gestion des erreurs : vérification de l'existence des personnes
        if (p1 == null) {
            // On lève l'Exception SaisieInvalideException
            throw new SaisieInvalideException("La personne \"" + nom1 + "\" n'existe pas dans le groupe.");
        }
        if (p2 == null) {
            // On lève l'Exception SaisieInvalideException
            throw new SaisieInvalideException("La personne \"" + nom2 + "\" n'existe pas dans le groupe.");
        }

        // Gestion des erreurs : cas où l'utilisateur demande d'échanger une personne avec elle-même
        if (p1.equals(p2)) {
            throw new SaisieInvalideException("Impossible d'échanger : la même personne (\"" + nom1 + "\") a été donnée deux fois.");
        }

        // Vérification qu'elles ont bien une chambre attribuée avant de faire l'échange
        if (!attribution.containsKey(p1) || !attribution.containsKey(p2)) {
            throw new SaisieInvalideException("Impossible d'échanger : au moins l'une de ces personnes n'a pas encore de chambre.");
        }

        // On fait l'échange à partir de là, après la vérification
        echangerChambres(p1, p2);
    }


    /**
     * Échange directement les chambres de deux objets Personne.
     * Utilisé notamment par les solveurs pour tester des permutations rapidement.
     *
     * @param p1 La première personne.
     * @param p2 La seconde personne.
     * @throws IllegalArgumentException si au moins l'une des deux personnes n'a pas encore de chambre.
     */
    public void echangerChambres(Personne p1, Personne p2) {
        String chambre1 = attribution.get(p1);
        String chambre2 = attribution.get(p2);
        if (chambre1 == null || chambre2 == null) {
            throw new IllegalArgumentException("Impossible d'échanger : au moins l'une des personnes n'a pas de chambre.");
        }
        attribution.put(p1, chambre2);
        attribution.put(p2, chambre1);
    }

    /**
     * Vérifie si une personne est jalouse selon les règles métier du sujet.
     * Une personne est jalouse si au moins un de ses voisins de conflit possède une chambre qu'elle préfère à la sienne.
     *
     * @param personne La personne dont on veut évaluer la jalousie.
     * @return true si la personne est jalouse, false sinon.
     * @throws IllegalArgumentException Si la personne n'a pas encore de chambre attribuée.
     */
    public boolean estJalouse(Personne personne) {
        // Récupère la position de la chambre dans la liste de la personne
        String chambrePersonne = this.attribution.get(personne);

        // Si la chambre n'a pas encore été affectée
        if (chambrePersonne == null) {
            throw new IllegalArgumentException(personne.getNom() + " n'a pas de chambre.");
        }

        // On récupère les gens que la personne aime pas
        Set<Personne> voisinsConflits = this.groupe.getVoisinsConflit(personne);

        for (Personne pConflit : voisinsConflits) {
            String chambrePConflit = this.attribution.get(pConflit);

            // Regarde si le rang de la chambre de la personne qu'elle n'aime pas est plus haut que la sienne
            if (chambrePConflit != null && personne.prefere(chambrePConflit, chambrePersonne)) {
                return true;
            }
        }
        return false;
    }


    /**
     * Calcule le coût de l'affectation. Le coût correspond au nombre total de personnes jalouses.
     *
     * @return Le nombre de personnes jalouses.
     */
    public int calculerCout() {
        int cout = 0; // le compteur qui représente le coût (qu'on va donc renvoyer à la fin)
        // On calcule le coût de l'affectation en sommant le nombre de personnes jalouses
        for (Personne p : groupe.getPersonnes()) {
            if (attribution.containsKey(p) && estJalouse(p)) {
                // Une personne jalouse de plusieurs voisins ne compte que pour 1
                // Ce n'est pas le nombre de personnes dont elle est jalouse
                cout++;
            }
        }
        return cout;
    }


    /**
     * Affiche clairement l'affectation.
     *
     * @return Une chaîne de caractères formatée (ex: "A:2\nB:1\nC:3").
     */
    public String toString() {
        // StringBuilder car on fait une boucle où l'on modifie plein de fois la chaîne de caractères.
        // On évite ainsi de recréer un String à chaque tour de boucle.
        StringBuilder sb = new StringBuilder();

        // On ajoute chaque personne à la chaîne une à une, sous le format "Nom:Chambre" puis un retour à la ligne.
        for (Personne p : groupe.getPersonnes()) {
            if (attribution.containsKey(p)) {
                sb.append(p.getNom()).append(":").append(attribution.get(p)).append("\n"); // Retour à la ligne
            }
        }

        return sb.toString().trim(); // On enlève le dernier saut de ligne superflu
    }


    /**
     * Retourne le nom de la chambre actuellement attribuée à la personne donnée.
     *
     * @param personne La personne concernée.
     * @return Le nom de sa chambre, ou null si aucune chambre ne lui est attribuée.
     */
    public String getChambre(Personne personne) {
        return this.attribution.get(personne);
    }
}