

import java.util.ArrayList;

public class DetectionPalette {

    private static final float SEUIL_SAUT = 10f;  // cm
    private static final float DIST_MAX = 150f;   // cm

    private static final int LARGEUR_MIN = 2;
    private static final int LARGEUR_MAX = 60;

    public static ArrayList<Mesure> detecter(
            ArrayList<Mesure> mesures) {

        ArrayList<Mesure> palets = new ArrayList<Mesure>();

        int n = mesures.size();
        int i = 1;

        while (i < n) {

            float avant = mesures.get(i - 1).getDistance();
            float actuel = mesures.get(i).getDistance();

            // Ignorer les mesures invalides
            if (avant <= 0 || actuel <= 0) {
                i++;
                continue;
            }

            // Détection du début d'une palette
            float saut = avant - actuel;

            if (saut > SEUIL_SAUT) {

                int debut = i;
                int j = i + 1;

                // Recherche de la fin de la zone proche
                while (j < n) {

                    float d1 = mesures.get(j - 1).getDistance();
                    float d2 = mesures.get(j).getDistance();

                    if (d1 <= 0 || d2 <= 0) {
                        break;
                    }

                    if (d2 - d1 > SEUIL_SAUT) {
                        break;
                    }

                    j++;
                }

                int largeur = j - debut;

                // Vérifier la fin de la palette
                boolean finDetectee = false;

                if (j < n) {
                    float d1 = mesures.get(j - 1).getDistance();
                    float d2 = mesures.get(j).getDistance();

                    finDetectee =
                        d1 > 0 && d2 > 0
                        && d2 - d1 > SEUIL_SAUT;
                }

                if (finDetectee
                        && largeur >= LARGEUR_MIN
                        && largeur <= LARGEUR_MAX) {

                    float min = Float.MAX_VALUE;

                    for (int k = debut; k < j; k++) {
                        float d = mesures.get(k).getDistance();

                        if (d > 0 && d < min) {
                            min = d;
                        }
                    }

                    float angle =
                        (mesures.get(debut).getAngle()
                        + mesures.get(j - 1).getAngle()) / 2f;

                    if (min < DIST_MAX) {
                        palets.add(new Mesure(angle, min));
                    }
                }

                i = j + 1;

            } else {
                i++;
            }
        }

        return palets;
    }

    // Retourne la palette la plus proche
    public static Mesure plusProche(
            ArrayList<Mesure> palets) {

        Mesure meilleure = null;

        for (Mesure p : palets) {

            if (meilleure == null
                    || p.getDistance() < meilleure.getDistance()) {

                meilleure = p;
            }
        }

        return meilleure;
    }
}
