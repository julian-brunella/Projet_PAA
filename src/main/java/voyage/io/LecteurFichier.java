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
 * Permet de lire et de vérifier que le fichier texte donné respecte bien les conditions de lecture
 */

public class LecteurFichier{
    //Ordre exigé dans le projet
    private static final int ETAPE_PERSONNE=1;
    private static final int ETAPE_CHAMBRE=2;
    private static final int ETAPE_DETESTE=3;
    private static final int ETAPE_PREFERENCES=4;

    /**
     * Lit le fichier et construit l'objet Groupe si les critères sont respectés
     * @param cheminFichier le chemin vers le fichier
     * @return Le groupe
     * @throws IOException erreur si le fichier n'existe pas ou illisible
     * @throws FormatFichierException erreur si le fichier ne respecte pas les critères
     */

    public static Groupe lireGroupe(String cheminFichier) throws IOException,FormatFichierException{
        File fichier=new File(cheminFichier);
        if (!fichier.exists() || !fichier.isFile()){
            throw new IOException("Le fichier "+cheminFichier+ " est introuvable.");
        }
        Groupe groupe=new Groupe();
        int etape=ETAPE_PERSONNE;
        int numLigne=0;

        try (BufferedReader br=new BufferedReader(new FileReader(fichier))){
            String ligne;
            //Des tests pour s'assurer que le fichier est conforme aux critères
            while ((ligne=br.readLine())!=null){
                numLigne++;
                ligne=ligne.trim();

                if (ligne.isEmpty()){
                    continue;
                }

                if (!ligne.endsWith(".")){
                    throw new FormatFichierException(numLigne,"Il manque un point à la fin de la ligne.");
                }

                //On enlève le point
                String sansPoint=ligne.substring(0,ligne.length()-1).trim();

                //Verification des parenthèses
                int indexOuvrante=sansPoint.indexOf('(');
                int indexFermante=sansPoint.lastIndexOf(')');
                if (indexOuvrante==-1 || indexFermante==-1 || indexFermante!=sansPoint.length()-1 || indexOuvrante>indexFermante){
                    throw new FormatFichierException(numLigne, "Parenthèses mal placées dans le fichier.");
                }

                String motCle=sansPoint.substring(0,indexOuvrante).trim();
                String contenu=sansPoint.substring(indexOuvrante+1,indexFermante).trim();

                if (contenu.isEmpty()){
                    throw new FormatFichierException(numLigne,"Erreur, aucun paramètre donné.");
                }
                if (contenu.startsWith(",") || contenu.endsWith(",")){
                    throw new FormatFichierException(numLigne,"Paramètres ou virgule en trop dans le fichier.");
                }

                //Decoupage de la ligne pour s'occuper un par un des paramètres
                String[] brutArgs=contenu.split(",");
                String[] args=new String[brutArgs.length];

                for (int i=0;i<brutArgs.length;i++){
                    String arg=brutArgs[i].trim();
                    if (arg.isEmpty()){
                        throw new FormatFichierException(numLigne,"Paramètre vide entre deux virgules.");
                    }
                    if (!arg.matches("[a-zA-Z0-9]+")) {
                        throw new FormatFichierException(numLigne, "Le nom \"" + arg + "\" est invalide (seules les lettres et les chiffres sont autorisés).");
                    }
                    args[i]=arg;
                }

                //Vérification de l'ordre des paramètres
                switch (motCle){
                    case "personne":
                        if (etape!=ETAPE_PERSONNE){
                            throw new FormatFichierException(numLigne,"Mauvais endroit pour déclarer les personnes.");
                        }
                        traiterPersonne(groupe,args,numLigne);
                        break;

                    case "chambre":
                        if (etape == ETAPE_PERSONNE) {
                            if (groupe.getPersonnes().isEmpty()) {
                                throw new FormatFichierException(numLigne, "Vous devez définir au moins une personne avant de définir les chambres.");
                            }
                            etape = ETAPE_CHAMBRE;
                        }
                        else if (etape !=ETAPE_CHAMBRE){
                            throw new FormatFichierException(numLigne,"Mauvais endroit pour déclarer les chambres.");
                        }
                        traiterChambre(groupe,args,numLigne);
                        break;

                    case "deteste":
                        if (etape==ETAPE_CHAMBRE){
                            if (groupe.getPersonnes().size() != groupe.getNbChambres()) {
                                throw new FormatFichierException(numLigne, "Le nombre de chambres (" + groupe.getNbChambres() + ") doit être égal au nombre de personnes (" + groupe.getPersonnes().size() + ").");
                            }
                            etape=ETAPE_DETESTE;
                        }
                        else if (etape!=ETAPE_DETESTE){
                            throw new FormatFichierException(numLigne,"Mauvais endroit pour déclarer les relations deteste.");
                        }
                        traiterDeteste(groupe,args,numLigne);
                        break;

                    case "preferences":
                        if (etape==ETAPE_CHAMBRE){
                            if (groupe.getPersonnes().size() != groupe.getNbChambres()) {
                                throw new FormatFichierException(numLigne, "Le nombre de chambres (" + groupe.getNbChambres() + ") doit être égal au nombre de personnes (" + groupe.getPersonnes().size() + ").");
                            }
                            etape = ETAPE_PREFERENCES;
                        }
                        else if (etape==ETAPE_DETESTE){
                            etape=ETAPE_PREFERENCES;
                        }
                        else if (etape!=ETAPE_PREFERENCES){
                            throw new FormatFichierException(numLigne,"Mauvais endroit pour déclarer les relations preferences.");
                        }
                        traiterPreferences(groupe,args,numLigne);
                        break;
                    
                    default:
                        throw new FormatFichierException(numLigne,"Mot clé : "+motCle+" inconnu.");
                }
            }
        }
        validerCoherenceGlobale(groupe);
        return groupe;
    }

    private static void traiterPersonne(Groupe groupe,String[] args,int numLigne) throws FormatFichierException{
        if (args.length!=1){
            throw new FormatFichierException(numLigne,"Personne attend un seul paramètre.");
        }
        if (groupe.getPersonne(args[0])!=null){
            throw new FormatFichierException(numLigne,"La personne "+args[0]+" a déjà été définie.");
        }
        groupe.ajouterPersonne(args[0]);
    } 

    private static void traiterChambre(Groupe groupe, String[] args, int numLigne) throws FormatFichierException{
        if (args.length!=1){
            throw new FormatFichierException(numLigne, "Chambre attend un seul paramètre.");
        }
        if (groupe.getChambres().contains(args[0])){
            throw new FormatFichierException(numLigne,"La chambre "+args[0]+" a déjà été définie.");
        }
        groupe.ajouterChambre(args[0]);
    }

    private static void traiterDeteste(Groupe groupe, String[] args,int numLigne) throws FormatFichierException{
        if (args.length!=2){
            throw new FormatFichierException(numLigne,"Deteste attend deux paramètres.");
        }

        Personne p1=groupe.getPersonne(args[0]);
        Personne p2=groupe.getPersonne(args[1]);

        if (p1==null){
            throw new FormatFichierException(numLigne, "La personne "+ args[0]+ " n'existe pas.");
        }
        if (p2==null){
            throw new FormatFichierException(numLigne, "La personne "+args[1]+" n'existe pas.");
        }
        if (p1.equals(p2)){
            throw new FormatFichierException(numLigne, "Les deux personnes données sont les mêmes.");
        }
        if (groupe.getVoisinsConflit(p1).contains(p2)){
            throw new FormatFichierException(numLigne,"La relation entre "+args[0]+ " et "+args[1]+" est déjà définie.");
        }

        groupe.ajouterRelationConflit(args[0],args[1]);
    }

    private static void traiterPreferences(Groupe groupe, String[] args, int numLigne) throws FormatFichierException{
        int nbChambres=groupe.getNbChambres();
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

        List<String> prefs=new ArrayList<>();
        for (int i=1;i<args.length;i++){
            prefs.add(args[i]);
        }

        try{
            groupe.definirPreferences(nomPersonne,prefs);
        } catch (SaisieInvalideException e){
            throw new FormatFichierException(numLigne,e.getMessage());
        }
    }

    private static void validerCoherenceGlobale(Groupe groupe) throws FormatFichierException{
        int nbPersonnes=groupe.getPersonnes().size();
        int nbChambres=groupe.getNbChambres();

        if (nbPersonnes==0){
            throw new FormatFichierException(-1,"Le fichier ne contient personne.");
        }
        if (nbPersonnes!=nbChambres){
            throw new FormatFichierException(-1, "Le nombre de personnes n'est pas le même que le nombre de chambres.");
        }

        ArrayList<Personne> sansPrefs=groupe.obtenirPersonnesSansPreferencesValides();
        if (!sansPrefs.isEmpty()){
            StringBuilder noms=new StringBuilder();

            for (int i=0;i<sansPrefs.size();i++){
                noms.append(sansPrefs.get(i).getNom());
                if (i<sansPrefs.size()-1){
                    noms.append(", ");
                }
            }
            throw new FormatFichierException(-1, "Préférences manquantes pour : "+noms+".");
        }
    }
}