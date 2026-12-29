package main.java.voyage.exception;

/**
 * Exception lancée lorsqu'il y a une erreur de syntaxe, d'ordre ou de cohérence
 */

public class FormatFichierException extends Exception {
    /** Numéro de la ligne où l'erreur est survenue, ou -1 pour une erreur globale. */
    private final int numeroLigne;

    /**
     * Récupère le numéro de la ligne où l'erreur a lieu et affiche un message d'erreur
     *
     * @param numeroLigne numéro de la ligne où l'erreur a lieu
     * @param message     message expliquant l'erreur
     */
    public FormatFichierException(int numeroLigne, String message) {
        super(numeroLigne > 0 ? "Erreur à la ligne " + numeroLigne + " : " + message : "Erreur dans le fichier : " + message);
        this.numeroLigne = numeroLigne;
    }

    /**
     * Retourne le numéro de la ligne où l'erreur est survenue, ou -1 pour une erreur globale.
     *
     * @return Le numéro de ligne de l'erreur.
     */
    public int getNumeroLigne() {
        return numeroLigne;
    }
}