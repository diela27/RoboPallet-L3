import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class DetectPalets {

    private static final float DISTANCE_MIN = 0.33f;
    private static final float DISTANCE_MAX = 1.50f;

    private static final float SEUIL_VARIATION = 0.07f;
    private static final float ECART_GROUPE = 0.05f;

    private static final float MARGE_CENTRE = 0.04f;

    private static final boolean FILTRE_BORDS_NETS = false;

    private static final float MARGE_BORD = 0.03f;

    private static boolean valide(float distance) {
        return !Float.isNaN(distance)
            && !Float.isInfinite(distance)
            && distance > 0.02f
            && distance <= DISTANCE_MAX;
    }

    //ji
    private static ArrayList<float[]> construireGroupes(
            ArrayList<Mesure> mesures) {

        int n = mesures.size();
        ArrayList<float[]> groupes = new ArrayList<float[]>();
        int i = 0;

        while (i < n) {
            float d = mesures.get(i).getDistance();

            if (!valide(d)) {
                i++;
                continue;
            }

            float min = d;
            float max = d;
            int j = i + 1;

            while (j < n && valide(mesures.get(j).getDistance())) {
                float x = mesures.get(j).getDistance();

                if (Math.max(max, x) - Math.min(min, x)
                        >= ECART_GROUPE) {
                    break;
                }

                min = Math.min(min, x);
                max = Math.max(max, x);
                j++;
            }

            groupes.add(new float[] { i, j - 1, min, max });
            i = j;
        }

        return groupes;
    }

   
    private static float centreGroupe(
            ArrayList<Mesure> mesures,
            int debut,
            int fin) {

        float a1 = mesures.get(debut).getAngle();
        float a2 = mesures.get(fin).getAngle();
        return (a1 + a2) / 2.0f;
    }


    private static float centrePondere(
            ArrayList<Mesure> mesures,
            int debut,
            int fin) {

        float min = Float.MAX_VALUE;

        for (int i = debut; i <= fin; i++) {
            float d = mesures.get(i).getDistance();
            if (valide(d) && d < min) {
                min = d;
            }
        }

        float seuil = min + MARGE_CENTRE;
        float sommeAngles = 0.0f;
        float sommePoids = 0.0f;

        for (int i = debut; i <= fin; i++) {
            Mesure m = mesures.get(i);
            float d = m.getDistance();

            if (valide(d) && d <= seuil) {
                float poids = 1.0f
                        / Math.max(0.001f, d - min + 0.005f);
                sommeAngles += m.getAngle() * poids;
                sommePoids += poids;
            }
        }

        if (sommePoids == 0.0f) {
            return centreGroupe(mesures, debut, fin);
        }

        return sommeAngles / sommePoids;
    }

    // UN SEUL PALET
    public static Mesure trouver(ArrayList<Mesure> mesures) {
        ArrayList<Mesure> tous = trouverTous(mesures);

        if (tous.isEmpty()) {
            return null;
        }

        return tous.get(0);
    }

 
    public static ArrayList<Mesure> trouverTous(
            ArrayList<Mesure> mesures) {

        int n = mesures.size();
        ArrayList<Mesure> resultat = new ArrayList<Mesure>();

        if (n < 3) {
            return resultat;
        }

        ArrayList<float[]> groupes = construireGroupes(mesures);

        for (float[] g : groupes) {
            int debut = (int) g[0];
            int fin = (int) g[1];
            float min = g[2];
            float max = g[3];

            
            if (min < DISTANCE_MIN) {
                continue;
            }

            if (FILTRE_BORDS_NETS) {
                float avant = debut > 0
                        ? mesures.get(debut - 1).getDistance()
                        : Float.NaN;
                float apres = fin < n - 1
                        ? mesures.get(fin + 1).getDistance()
                        : Float.NaN;

                if (!estLoin(avant, max) || !estLoin(apres, max)) {
                    continue;
                }
            }

            float angle = centrePondere(mesures, debut, fin);
            resultat.add(new Mesure(angle, min));
        }

        Collections.sort(resultat, new Comparator<Mesure>() {
            public int compare(Mesure a, Mesure b) {
                return Float.compare(a.getDistance(), b.getDistance());
            }
        });

        return resultat;
    }

    private static boolean estLoin(float voisin, float maxGroupe) {
        if (!valide(voisin)) {
            return true;
        }
        return voisin >= maxGroupe + MARGE_BORD;
    }

    public static float centreMiHauteur(ArrayList<Mesure> mesures) {

        int n = mesures.size();
        if (n < 3) {
            return Float.NaN;
        }

        int idxMin = -1;
        float min = Float.MAX_VALUE;
        float max = 0.0f;
        boolean fondLointain = false;

        for (int i = 0; i < n; i++) {
            float d = mesures.get(i).getDistance();

            if (!valide(d)) {
                fondLointain = true;
                continue;
            }

            if (d < min) {
                min = d;
                idxMin = i;
            }

            if (d > max) {
                max = d;
            }
        }

        if (idxMin < 0) {
            return Float.NaN;
        }

        if (!fondLointain && max - min < SEUIL_VARIATION) {
            return Float.NaN;
        }

        float seuil = min + MARGE_CENTRE;
        float sommeX = 0.0f;
        float sommeY = 0.0f;
        float sommePoids = 0.0f;

        for (int i = 0; i < n; i++) {
            Mesure m = mesures.get(i);
            float d = m.getDistance();

            if (!valide(d) || d > seuil) {
                continue;
            }

            float poids = 1.0f
                    / Math.max(0.001f, d - min + 0.005f);
            double rad = Math.toRadians(m.getAngle());
            sommeX += (float) Math.cos(rad) * poids;
            sommeY += (float) Math.sin(rad) * poids;
            sommePoids += poids;
        }

        if (sommePoids == 0.0f) {
            return Float.NaN;
        }

        double angle = Math.toDegrees(Math.atan2(sommeY, sommeX));
        if (angle < 0.0) {
            angle += 360.0;
        }

        return (float) angle;
    }
}