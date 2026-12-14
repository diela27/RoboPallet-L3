
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

// Classe permettant de détecter les palettes à partir des mesures du capteur ultrason
public class DetectPalets {

    // Distance minimale pour considérer un objet comme une palette
    private static final float DISTANCE_MIN = 0.33f;

    // Distance maximale de détection des objets
    private static final float DISTANCE_MAX = 1.50f;

    // Variation minimale de distance utilisée pour distinguer un objet du fond
    private static final float SEUIL_VARIATION = 0.07f;

    // Écart maximal de distance autorisé entre les mesures d'un même groupe
    private static final float ECART_GROUPE = 0.05f;

    // Marge ajoutée à la distance minimale pour calculer le centre du groupe
    private static final float MARGE_CENTRE = 0.04f;

    // Activation ou désactivation du filtre permettant de vérifier les bords des groupes
    private static final boolean FILTRE_BORDS_NETS = false;

    // Marge minimale utilisée pour vérifier l'écart entre un groupe et ses voisins
    private static final float MARGE_BORD = 0.03f;

    // Méthode permettant de vérifier si une distance mesurée est exploitable
    private static boolean valide(float distance) {

        // Vérifier que la distance n'est ni NaN ni infinie
        // et qu'elle est comprise dans les limites autorisées
        return !Float.isNaN(distance)
            && !Float.isInfinite(distance)
            && distance > 0.02f
            && distance <= DISTANCE_MAX;
    }

    // Méthode permettant de regrouper les mesures proches en distance
    // Chaque groupe représente une zone potentielle de détection d'une palette
    private static ArrayList<float[]> construireGroupes(
            ArrayList<Mesure> mesures) {

        // Récupérer le nombre total de mesures
        int n = mesures.size();

        // Liste qui contiendra les groupes construits
        ArrayList<float[]> groupes = new ArrayList<float[]>();

        // Indice de départ du parcours des mesures
        int i = 0;

        // Parcourir toutes les mesures disponibles
        while (i < n) {

            // Récupérer la distance de la mesure actuelle
            float d = mesures.get(i).getDistance();

            // Ignorer les mesures invalides
            if (!valide(d)) {
                i++;
                continue;
            }

            // Initialiser les distances minimale et maximale du groupe
            float min = d;
            float max = d;

            // Indice de la mesure suivante
            int j = i + 1;

            // Continuer à regrouper les mesures tant qu'elles sont valides
            while (j < n && valide(mesures.get(j).getDistance())) {

                // Récupérer la distance de la mesure suivante
                float x = mesures.get(j).getDistance();

                // Vérifier si l'écart entre les distances dépasse le seuil autorisé
                if (Math.max(max, x) - Math.min(min, x)
                        >= ECART_GROUPE) {
                    break;
                }

                // Mettre à jour la distance minimale du groupe
                min = Math.min(min, x);

                // Mettre à jour la distance maximale du groupe
                max = Math.max(max, x);

                // Passer à la mesure suivante
                j++;
            }

            // Ajouter le groupe avec :
            // indice de début, indice de fin, distance minimale et distance maximale
            groupes.add(new float[] { i, j - 1, min, max });

            // Continuer le parcours après le dernier élément du groupe
            i = j;
        }

        // Retourner la liste des groupes détectés
        return groupes;
    }

    // Méthode permettant de calculer le centre angulaire d'un groupe
    private static float centreGroupe(
            ArrayList<Mesure> mesures,
            int debut,
            int fin) {

        // Récupérer l'angle de la première mesure du groupe
        float a1 = mesures.get(debut).getAngle();

        // Récupérer l'angle de la dernière mesure du groupe
        float a2 = mesures.get(fin).getAngle();

        // Calculer et retourner la moyenne des deux angles
        return (a1 + a2) / 2.0f;
    }

    // Méthode permettant de calculer le centre angulaire pondéré d'un groupe
    // Les mesures les plus proches ont un poids plus important
    private static float centrePondere(
            ArrayList<Mesure> mesures,
            int debut,
            int fin) {

        // Initialiser la distance minimale avec la plus grande valeur possible
        float min = Float.MAX_VALUE;

        // Parcourir les mesures du groupe pour trouver la distance minimale
        for (int i = debut; i <= fin; i++) {

            // Récupérer la distance de la mesure actuelle
            float d = mesures.get(i).getDistance();

            // Conserver la plus petite distance valide
            if (valide(d) && d < min) {
                min = d;
            }
        }

        // Définir le seuil des mesures proches de la distance minimale
        float seuil = min + MARGE_CENTRE;

        // Initialiser les sommes utilisées pour la moyenne pondérée
        float sommeAngles = 0.0f;
        float sommePoids = 0.0f;

        // Parcourir les mesures du groupe
        for (int i = debut; i <= fin; i++) {

            // Récupérer la mesure actuelle et sa distance
            Mesure m = mesures.get(i);
            float d = m.getDistance();

            // Ne conserver que les mesures valides et suffisamment proches
            if (valide(d) && d <= seuil) {

                // Calculer le poids de la mesure
                // Plus la distance est proche du minimum, plus le poids est élevé
                float poids = 1.0f
                        / Math.max(0.001f, d - min + 0.005f);

                // Ajouter l'angle pondéré à la somme des angles
                sommeAngles += m.getAngle() * poids;

                // Ajouter le poids à la somme totale des poids
                sommePoids += poids;
            }
        }

        // Si aucun poids n'a été calculé, utiliser le centre classique du groupe
        if (sommePoids == 0.0f) {
            return centreGroupe(mesures, debut, fin);
        }

        // Retourner le centre angulaire calculé par moyenne pondérée
        return sommeAngles / sommePoids;
    }

    // Méthode permettant de trouver une seule palette
    // Elle retourne la palette la plus proche ou null si aucune n'est détectée
    public static Mesure trouver(ArrayList<Mesure> mesures) {

        // Détecter toutes les palettes présentes
        ArrayList<Mesure> tous = trouverTous(mesures);

        // Vérifier si aucune palette n'a été détectée
        if (tous.isEmpty()) {
            return null;
        }

        // Retourner la première palette de la liste, donc la plus proche
        return tous.get(0);
    }

    // Méthode permettant de détecter toutes les palettes présentes
    public static ArrayList<Mesure> trouverTous(
            ArrayList<Mesure> mesures) {

        // Récupérer le nombre total de mesures
        int n = mesures.size();

        // Créer la liste qui contiendra les palettes détectées
        ArrayList<Mesure> resultat = new ArrayList<Mesure>();

        // Vérifier que le nombre de mesures est suffisant
        if (n < 3) {
            return resultat;
        }

        // Construire les groupes de mesures proches
        ArrayList<float[]> groupes = construireGroupes(mesures);

        // Parcourir chaque groupe détecté
        for (float[] g : groupes) {

            // Récupérer l'indice de début et l'indice de fin du groupe
            int debut = (int) g[0];
            int fin = (int) g[1];

            // Récupérer les distances minimale et maximale du groupe
            float min = g[2];
            float max = g[3];

            // Ignorer les groupes trop proches du robot
            if (min < DISTANCE_MIN) {
                continue;
            }

            // Vérifier les bords du groupe uniquement si le filtre est activé
            if (FILTRE_BORDS_NETS) {

                // Récupérer la distance de la mesure précédente si elle existe
                float avant = debut > 0
                        ? mesures.get(debut - 1).getDistance()
                        : Float.NaN;

                // Récupérer la distance de la mesure suivante si elle existe
                float apres = fin < n - 1
                        ? mesures.get(fin + 1).getDistance()
                        : Float.NaN;

                // Rejeter le groupe si ses bords ne sont pas suffisamment nets
                if (!estLoin(avant, max) || !estLoin(apres, max)) {
                    continue;
                }
            }

            // Calculer l'angle central du groupe avec une moyenne pondérée
            float angle = centrePondere(mesures, debut, fin);

            // Ajouter la palette détectée avec son angle et sa distance minimale
            resultat.add(new Mesure(angle, min));
        }

        // Trier les palettes détectées par distance croissante
        // La palette la plus proche sera placée en première position
        Collections.sort(resultat, new Comparator<Mesure>() {
            public int compare(Mesure a, Mesure b) {
                return Float.compare(a.getDistance(), b.getDistance());
            }
        });

        // Retourner la liste des palettes détectées et triées
        return resultat;
    }

    // Méthode permettant de vérifier si une mesure voisine est suffisamment éloignée du groupe
    private static boolean estLoin(float voisin, float maxGroupe) {

        // Une mesure invalide est considérée comme une absence de voisin exploitable
        if (!valide(voisin)) {
            return true;
        }

        // Vérifier que la distance du voisin dépasse celle du groupe avec une marge
        return voisin >= maxGroupe + MARGE_BORD;
    }

    // Méthode permettant de déterminer le centre angulaire d'un objet
    // à partir des mesures proches de sa distance minimale
    public static float centreMiHauteur(ArrayList<Mesure> mesures) {

        // Récupérer le nombre total de mesures
        int n = mesures.size();

        // Vérifier que le nombre de mesures est suffisant
        if (n < 3) {
            return Float.NaN;
        }

        // Initialiser l'indice de la mesure la plus proche
        int idxMin = -1;

        // Initialiser les distances minimale et maximale
        float min = Float.MAX_VALUE;
        float max = 0.0f;

        // Indiquer si une mesure invalide correspond à un fond lointain
        boolean fondLointain = false;

        // Parcourir toutes les mesures pour rechercher les distances extrêmes
        for (int i = 0; i < n; i++) {

            // Récupérer la distance de la mesure actuelle
            float d = mesures.get(i).getDistance();

            // Si la mesure est invalide, signaler un fond lointain
            if (!valide(d)) {
                fondLointain = true;
                continue;
            }

            // Mettre à jour la distance minimale et son indice
            if (d < min) {
                min = d;
                idxMin = i;
            }

            // Mettre à jour la distance maximale
            if (d > max) {
                max = d;
            }
        }

        // Si aucune mesure valide n'a été trouvée, retourner NaN
        if (idxMin < 0) {
            return Float.NaN;
        }

        // Si le fond n'est pas lointain et que la variation est trop faible,
        // considérer qu'il n'y a pas de variation significative
        if (!fondLointain && max - min < SEUIL_VARIATION) {
            return Float.NaN;
        }

        // Définir le seuil des mesures proches de la distance minimale
        float seuil = min + MARGE_CENTRE;

        // Initialiser les sommes des coordonnées et des poids
        float sommeX = 0.0f;
        float sommeY = 0.0f;
        float sommePoids = 0.0f;

        // Parcourir toutes les mesures pour calculer le centre pondéré
        for (int i = 0; i < n; i++) {

            // Récupérer la mesure actuelle et sa distance
            Mesure m = mesures.get(i);
            float d = m.getDistance();

            // Ignorer les mesures invalides ou trop éloignées du minimum
            if (!valide(d) || d > seuil) {
                continue;
            }

            // Calculer le poids de la mesure en fonction de sa proximité
            float poids = 1.0f
                    / Math.max(0.001f, d - min + 0.005f);

            // Convertir l'angle en radians pour les calculs trigonométriques
            double rad = Math.toRadians(m.getAngle());

            // Calculer la coordonnée horizontale pondérée
            sommeX += (float) Math.cos(rad) * poids;

            // Calculer la coordonnée verticale pondérée
            sommeY += (float) Math.sin(rad) * poids;

            // Ajouter le poids à la somme totale
            sommePoids += poids;
        }

        // Vérifier qu'au moins une mesure a été prise en compte
        if (sommePoids == 0.0f) {
            return Float.NaN;
        }

        // Calculer l'angle central à partir des coordonnées pondérées
        double angle = Math.toDegrees(Math.atan2(sommeY, sommeX));

        // Ramener l'angle dans l'intervalle [0, 360[
        if (angle < 0.0) {
            angle += 360.0;
        }

        // Retourner l'angle central calculé
        return (float) angle;
    }
}
