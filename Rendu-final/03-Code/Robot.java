
import java.util.ArrayList;
import java.io.FileWriter;
import java.io.IOException;

import lejos.utility.Delay;
/**
 * Classe principale qui coordonne le robot autonome.
 * Elle gère la détection des palets, les déplacements, la capture,
 * la livraison dans la zone de dépôt et le retour au point de départ.
 */
public class Robot {

    // Paramètres généraux de rotation, de vitesse et de déplacement.
    private static final float ANGLE_TOUR_COMPLET = 825.0f;

    private static final int VITESSE_APPROCHE = 400;
    private static final int VITESSE_RECUL = 400;

    private static final float DISTANCE_APPROCHE_MAX = 0.35f;
    private static final float DISTANCE_LENTE = 0.45f;
    private static final int VITESSE_APPROCHE_RAPIDE = 400;
    private static final long TIMEOUT_APPROCHE_MS = 150000;

    private static final int LARGEUR_BALAYAGE = 80;
    private static final int LARGEUR_SCAN_INITIAL = 160;

    private static final int VITESSE_ROTATION_FINE = 200;
    private static final int VITESSE_ORIENTATION = 300;

    private static final float CORRECTION_ANGLE = 3.0f;

    private static final int DUREE_BRAS_MS = 10000;
    private static final int VITESSE_CAPTURE = 400;
    private static final long TIMEOUT_CAPTURE_MS = 15000;
// Paramètres de détection des obstacles et de sécurité ultrasonore.
    private static final float DISTANCE_OBSTACLE = 0.15f;
    private static final int FENETRE_OBSTACLE = 5;
    private static final int LECTURES_OBSTACLE = 2;
    private static final long PERIODE_ULTRASON_MS = 40;

    private static final int VITESSE_TRANSIT = 400;
    private static final float DISTANCE_TRANSIT = 0.50f;

    private static final float DISTANCE_APPROCHE_MIN = 0.33f;
    private static final float DISTANCE_RECUL_CIBLE = 0.40f;
    private static final int LECTURES_SECURITE = 2;

    private static final float DEGAGEMENT_CM = 10.0f;
    private static final int VITESSE_DEGAGEMENT = 400;

    private static final boolean FERMER_BRAS_APRES_MUR = false;
// Paramètres utilisés pour rejoindre un mur latéral et la ligne de dépôt.
    private static final float ANGLE_COTE = 90.0f;
    private static final float DISTANCE_MUR_COTE = 0.25f;
    private static final float DISTANCE_MUR_MAX = 2.50f;
    private static final float DEPLACEMENT_COTE_MAX_CM = 250.0f;
    
    private static final int VITESSE_COTE = 400;

    private static final float DISTANCE_LIGNE_MAX_CM = 400.0f;
    
    private static final int VITESSE_VERS_LIGNE = 600;
    private static final float DEGAGEMENT_DEPOT_CM = 20.0f;
    
    private static final float RECUL_APRES_CAPTURE_CM = 3.0f;

    private static final float RAYON_ZONE_DEPOT = 0.45f;
    private static final float RAYON_ZONE_ECHEC = 0.25f;
// Limites de la mission : nombre de palets, durée, scans et échecs autorisés.
    private static final int NB_PALETS_MAX = 9;
    private static final long DUREE_MAX_MS = 300000;
    private static final long MARGE_FIN_MS = 70000;

    private static final int ECHECS_MAX = 3;
    
    private static final int SCANS_MAX = NB_PALETS_MAX;

    private static final boolean TEST_ORIENTATION_SEULE = false;
// Représente une cible détectée sur le terrain avec ses coordonnées.
    private static class Cible {
        float x;
        float y;
        boolean visite;

        Cible(float x, float y) {
            this.x = x;
            this.y = y;
            this.visite = false;
        }
    }
// Mémorise les informations nécessaires pour annuler ou inverser un trajet de livraison.
    private static class TrajetDepot {
        final float xDepart;
        final float yDepart;
        final float capDepart;
        float angleCote;
        float distanceCoteCm;
        float distanceLigneCm;
        float reculDepotCm;

        TrajetDepot(float x, float y, float cap) {
            xDepart = x;
            yDepart = y;
            capDepart = cap;
        }
    }
 // Dernier trajet de livraison réussi, utilisé pour revenir au point de ramassage.
    private TrajetDepot dernierTrajetDepot;

    private Capteur capteur;
    private Mouvement mouvement;
    private Position position;

    private int numeroScan = 0;
    private Thread threadBras;
    private boolean brasOuvert = false;
    private boolean murDetecte = false;
// Liste des zones déjà testées ou présentant un échec, à éviter ensuite.
    private ArrayList<float[]> zonesInterdites =
            new ArrayList<float[]>();
 // Initialise les composants principaux du robot : capteurs, moteurs et position.
    public Robot() {
        capteur = new Capteur();
        mouvement = new Mouvement();
        position = new Position();
    }

    private float normaliserAngleSigne(float angle) {

        while (angle > 180.0f) {
            angle -= 360.0f;
        }

        while (angle <= -180.0f) {
            angle += 360.0f;
        }

        return angle;
    }
// Effectue un balayage frontal et enregistre les distances mesurées avec leurs angles.
    private ArrayList<Mesure> scanner() {

        ArrayList<Mesure> mesures = new ArrayList<Mesure>();

        mouvement.tournerDroiteDegres(
                LARGEUR_SCAN_INITIAL / 2.0f,
                ANGLE_TOUR_COMPLET,
                VITESSE_ROTATION_FINE);

        mouvement.initialiserEncodeurs();
        mouvement.demarrerRotationScan();

        float cibleTotale =
                LARGEUR_SCAN_INITIAL * ANGLE_TOUR_COMPLET / 360.0f;

        for (int k = 0; k <= LARGEUR_SCAN_INITIAL; k++) {

            float cible =
                    k * ANGLE_TOUR_COMPLET / 360.0f;

            while (mouvement.getRotationScan() < cible) {
                Delay.msDelay(2);
            }

            Delay.msDelay(10);

            float distance = capteur.getDistance();
            float angle = -LARGEUR_SCAN_INITIAL / 2.0f + k;

            mesures.add(new Mesure(angle, distance));
        }

        while (mouvement.getRotationScan() < cibleTotale) {
            Delay.msDelay(2);
        }

        mouvement.arreterRotationScan();

        mouvement.tournerDroiteDegres(
                LARGEUR_SCAN_INITIAL / 2.0f,
                ANGLE_TOUR_COMPLET,
                VITESSE_ROTATION_FINE);

        return mesures;
    }
// Réalise un balayage précis vers la gauche ou vers la droite autour de l’angle de départ.
    private ArrayList<Mesure> balayerFin(
            boolean versGauche,
            float angleDepart) {

        ArrayList<Mesure> mesures =
                new ArrayList<Mesure>();

        float cibleTotale =
                LARGEUR_BALAYAGE
                * ANGLE_TOUR_COMPLET / 360.0f;

        mouvement.initialiserEncodeurs();

        if (versGauche) {
            mouvement.demarrerRotationScan();
        } else {
            mouvement.demarrerRotationScanDroite();
        }

        for (int k = 0; k <= LARGEUR_BALAYAGE; k++) {

            float cible =
                    k * ANGLE_TOUR_COMPLET / 360.0f;

            while (mouvement.getRotationScan() < cible) {
                Delay.msDelay(2);
            }

            Delay.msDelay(10);

            float distance = capteur.getDistance();

            float angleRelatif = versGauche
                    ? angleDepart + k
                    : angleDepart - k;

            mesures.add(
                    new Mesure(angleRelatif, distance));
        }

        while (mouvement.getRotationScan() < cibleTotale) {
            Delay.msDelay(2);
        }

        mouvement.arreterRotationScan();

        return mesures;
    }
 // Compare deux balayages fins pour déterminer le centre de l’objet et corriger l’orientation du robot.
    private float affinerOrientation() {

        float demi = LARGEUR_BALAYAGE / 2.0f;

        mouvement.tournerDroiteDegres(
                demi,
                ANGLE_TOUR_COMPLET,
                VITESSE_ROTATION_FINE);

        ArrayList<Mesure> passeGauche =
                balayerFin(true, -demi);

        sauvegarder(passeGauche);

        ArrayList<Mesure> passeDroite =
                balayerFin(false, demi);

        sauvegarder(passeDroite);

        float c1 =
                DetectPalets.centreMiHauteur(passeGauche);

        float c2 =
                DetectPalets.centreMiHauteur(passeDroite);

        System.out.println(
                "CENTRE PASSE GAUCHE : " + c1);

        System.out.println(
                "CENTRE PASSE DROITE : " + c2);

        if (!Float.isNaN(c1)) {
            c1 = normaliserAngleSigne(c1);
        }

        if (!Float.isNaN(c2)) {
            c2 = normaliserAngleSigne(c2);
        }

        float cible;

        if (Float.isNaN(c1) && Float.isNaN(c2)) {

            System.out.println(
                    "AUCUN CENTRE FIABLE DETECTE");

            mouvement.tournerGaucheDegres(
                    demi,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ROTATION_FINE);

            return Float.NaN;

        } else if (Float.isNaN(c1)) {

            cible = c2;

        } else if (Float.isNaN(c2)) {

            cible = c1;

        } else {

            cible = (c1 + c2) / 2.0f;
        }

        System.out.println(
                "CENTRE FINAL : " + cible);

        float delta = cible + demi;

        if (delta > 0.1f) {

            mouvement.tournerGaucheDegres(
                    delta,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ROTATION_FINE);

        } else if (delta < -0.1f) {

            mouvement.tournerDroiteDegres(
                    -delta,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ROTATION_FINE);
        }

        return cible;
    }

    private float lireDistanceMediane() {

        float[] valeurs = new float[3];
        int nb = 0;

        for (int i = 0; i < 5 && nb < 3; i++) {

            float d = capteur.getDistance();

            if (!Float.isNaN(d)
                    && !Float.isInfinite(d)) {

                valeurs[nb] = d;
                nb++;
            }

            Delay.msDelay(30);
        }

        if (nb == 0) {
            return Float.NaN;
        }

        java.util.Arrays.sort(valeurs, 0, nb);

        return valeurs[nb / 2];
    }

    private boolean estProche(float d) {

        return !Float.isNaN(d)
                && !Float.isInfinite(d)
                && d > 0.02f
                && d <= DISTANCE_OBSTACLE;
    }

    private boolean approcherObjet() {

        float distance = lireDistanceMediane();

        if (Float.isNaN(distance)) {
            System.out.println(
                    "DISTANCE ILLISIBLE, PAS D'APPROCHE");
            return false;
        }

        System.out.println(
                "DISTANCE AVANT APPROCHE : " + distance);

        if (estProche(distance)) {

            mouvement.stoproue();
            murDetecte = true;

            System.out.println(
                    "MUR DETECTE AVANT APPROCHE");

            return false;
        }

        if (distance <= DISTANCE_APPROCHE_MAX) {

            System.out.println("DEJA ASSEZ PROCHE");

            return true;
        }

        int vitesseCourante = 0;
        int lecturesInvalides = 0;
        int lecturesMur = 0;

        long debut = System.currentTimeMillis();

        while (System.currentTimeMillis() - debut
                < TIMEOUT_APPROCHE_MS) {

            distance = capteur.getDistance();

            if (Float.isNaN(distance)
                    || Float.isInfinite(distance)) {

                lecturesInvalides++;

                if (lecturesInvalides >= 10) {

                    mouvement.stoproue();

                    System.out.println(
                            "APPROCHE : OBJET PERDU");

                    return false;
                }

                Delay.msDelay(30);
                continue;
            }

            lecturesInvalides = 0;

            if (estProche(distance)) {
                lecturesMur++;
            } else {
                lecturesMur = 0;
            }

            if (lecturesMur >= LECTURES_SECURITE) {

                mouvement.stoproue();
                murDetecte = true;

                System.out.println(
                        "MUR DETECTE A 15 CM");

                return false;
            }

            if (distance <= DISTANCE_APPROCHE_MAX) {

                mouvement.stoproue();

                Delay.msDelay(200);

                System.out.println(
                        "PROCHE DE L'OBJET : " + distance);

                return true;
            }

            int vitesse = distance > DISTANCE_LENTE
                    ? VITESSE_APPROCHE_RAPIDE
                    : VITESSE_APPROCHE;

            if (vitesse != vitesseCourante) {

                mouvement.avancerContinu(vitesse);

                vitesseCourante = vitesse;
            }

            Delay.msDelay(30);
        }

        mouvement.stoproue();

        System.out.println("APPROCHE TROP LONGUE");

        return false;
    }

    private float avancerSecurise(
            float cm,
            int vitesse) {

        mouvement.initialiserEncodeurs();

        long limite =
                (long) (cm * 30000.0f / vitesse) + 2000;

        long debut = System.currentTimeMillis();
        long dernierUltrason = 0;

        int lecturesProches = 0;

        mouvement.avancerContinu(vitesse);

        while (mouvement.getAvanceCm() < cm
                && System.currentTimeMillis() - debut
                < limite) {

            long maintenant = System.currentTimeMillis();

            if (maintenant - dernierUltrason
                    >= PERIODE_ULTRASON_MS) {

                dernierUltrason = maintenant;

                float d = capteur.getDistance();

                if (estProche(d)) {
                    lecturesProches++;
                } else {
                    lecturesProches = 0;
                }

                if (lecturesProches >= LECTURES_SECURITE) {

                    mouvement.stoproue();
                    murDetecte = true;

                    System.out.println(
                            "MUR DETECTE PENDANT LE TRANSIT");

                    break;
                }
            }

            Delay.msDelay(5);
        }

        mouvement.stoproue();

        return mouvement.getAvanceCm();
    }

    private void sauvegarder(
            ArrayList<Mesure> mesures) {

        numeroScan++;

        try {

            FileWriter writer =
                    new FileWriter("scan" + numeroScan + ".csv");

            writer.write("Angle;Distance\n");

            for (Mesure m : mesures) {

                writer.write(
                        m.getAngle() + ";"
                        + m.getDistance() + "\n");
            }

            writer.close();

        } catch (IOException e) {

            System.out.println(
                    "Erreur sauvegarde : " + e.getMessage());
        }
    }

    private void orienter(float angle) {

        angle = normaliserAngleSigne(angle - CORRECTION_ANGLE);

        if (angle > 0.0f) {

            mouvement.tournerGaucheDegres(
                    angle,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ORIENTATION);

        } else if (angle < 0.0f) {

            mouvement.tournerDroiteDegres(
                    -angle,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ORIENTATION);
        }
    }

    private void ouvrirBrasEnParallele() {

        if (brasOuvert) {
            threadBras = null;
            return;
        }

        brasOuvert = true;

        threadBras = new Thread(new Runnable() {

            public void run() {
                mouvement.ouvrirBras(DUREE_BRAS_MS);
            }
        });

        threadBras.start();
    }

    private void attendreBras() {

        if (threadBras != null) {

            try {
                threadBras.join();

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
            }
        }
    }

    private boolean capturerPalet() {

        murDetecte = false;

        ouvrirBrasEnParallele();

        attendreBras();
        Delay.msDelay(1000);

        mouvement.avancerContinu(VITESSE_CAPTURE);

        boolean touche = false;
        boolean obstacle = false;

        float distanceMur = Float.NaN;

        boolean[] fenetre =
                new boolean[FENETRE_OBSTACLE];

        int indice = 0;

        long dernierUltrason = 0;
        long debut = System.currentTimeMillis();

        while (System.currentTimeMillis() - debut
                < TIMEOUT_CAPTURE_MS) {

            if (capteur.estTouche()) {

                touche = true;
                break;
            }

            long maintenant = System.currentTimeMillis();

            if (maintenant - dernierUltrason
                    >= PERIODE_ULTRASON_MS) {

                dernierUltrason = maintenant;

                float d = capteur.getDistance();

                boolean proche = estProche(d);

                fenetre[indice] = proche;

                indice = (indice + 1) % fenetre.length;

                if (proche) {
                    distanceMur = d;
                }

                int nbProches = 0;

                for (int k = 0; k < fenetre.length; k++) {

                    if (fenetre[k]) {
                        nbProches++;
                    }
                }

                if (nbProches >= LECTURES_OBSTACLE) {

                    obstacle = true;
                    break;
                }
            }

            Delay.msDelay(10);
        }

        mouvement.stoproue();

        if (obstacle) {

            murDetecte = true;

            System.out.println(
                    "MUR DETECTE PENDANT LA CAPTURE");

            if (!Float.isNaN(distanceMur)) {

                System.out.println(
                        "DIST : " + distanceMur);
            }

            attendreBras();

            mouvement.fermerBras(DUREE_BRAS_MS);

            brasOuvert = false;

            return false;
        }

        attendreBras();

        mouvement.fermerBras(DUREE_BRAS_MS);

        brasOuvert = false;

        if (!touche) {

            System.out.println("PAS DE CONTACT");

            return false;
        }

        Delay.msDelay(200);

        System.out.println(
                capteur.estTouche()
                ? "PALET TENU"
                : "PALET SAISI");

        return true;
    }

    public boolean chercherEtPrendre() {

        System.out.println("DEBUT DU SCAN FRONTAL (-80 A +80)");

        ArrayList<Mesure> mesures = scanner();

        sauvegarder(mesures);

        System.out.println("SCAN FRONTAL TERMINE");

        Mesure candidat = DetectPalets.trouver(mesures);

        if (candidat == null) {

            System.out.println("AUCUN OBJET TROUVE");

            return false;
        }

        System.out.println(
                "CANDIDAT : " + candidat.getDistance()
                + " m A " + candidat.getAngle() + " degres");

        orienter(candidat.getAngle());

        if (TEST_ORIENTATION_SEULE) {

            float devant = lireDistanceMediane();

            System.out.println(
                    "ANGLE : " + candidat.getAngle());

            System.out.println(
                    "DISTANCE : " + candidat.getDistance());

            System.out.println(
                    "DEVANT : " + devant);

            return true;
        }

        System.out.println("APPROCHE DE L'OBJET");

        mouvement.initialiserEncodeurs();

        boolean approcheOK = approcherObjet();

        if (murDetecte) {

            degagerApresMur();

            System.out.println(
                    "MUR : DIRECTION ABANDONNEE");

            return false;
        }

        if (!approcheOK) {

            System.out.println("APPROCHE INCOMPLETE");

            return false;
        }

        System.out.println("AFFINAGE DE L'ORIENTATION");

        float correction = affinerOrientation();

        if (Float.isNaN(correction)) {

            System.out.println(
                    "ORIENTATION NON CONFIRMEE : CAPTURE ANNULEE");

            return false;
        }

        System.out.println("FACE A L'OBJET");

        System.out.println("CAPTURE");

        boolean capture = capturerPalet();

        if (capture) {

            System.out.println("PALET CAPTURE");

        } else if (!murDetecte) {

            System.out.println("CAPTURE RATEE");
        }

        if (murDetecte) {
            degagerApresMur();
        }

        return capture;
    }

    private void degagerApresMur() {

        mouvement.stoproue();

        float recule = mouvement.reculerCm(
                DEGAGEMENT_CM,
                VITESSE_DEGAGEMENT);

        position.avancer(-recule / 100.0f);

        System.out.println(
                "RECUL APRES MUR : " + recule + " CM");
    }

    private void tournerDe(float rel) {

        if (rel > 0.5f) {

            mouvement.tournerGaucheDegres(
                    rel,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ORIENTATION);

        } else if (rel < -0.5f) {

            mouvement.tournerDroiteDegres(
                    -rel,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ORIENTATION);
        }

        position.tourner(rel);
    }

    private void interdire(
            float x,
            float y,
            float rayon) {

        zonesInterdites.add(
                new float[] { x, y, rayon });
    }

    private boolean estInterdit(float x, float y) {

        for (float[] z : zonesInterdites) {

            float dx = x - z[0];
            float dy = y - z[1];

            if (Math.sqrt(dx * dx + dy * dy) < z[2]) {
                return true;
            }
        }

        return false;
    }

    private ArrayList<Cible> construireCibles(
            ArrayList<Mesure> candidats) {

        ArrayList<Cible> cibles =
                new ArrayList<Cible>();

        for (Mesure m : candidats) {

            double a = Math.toRadians(
                    position.getCap()
                    + m.getAngle()
                    - CORRECTION_ANGLE);

            float x = position.getX()
                    + (float) (
                    m.getDistance() * Math.cos(a));

            float y = position.getY()
                    + (float) (
                    m.getDistance() * Math.sin(a));

            if (!estInterdit(x, y)) {

                cibles.add(new Cible(x, y));
            }
        }

        return cibles;
    }

    private Cible plusProche(
            ArrayList<Cible> cibles) {

        Cible meilleure = null;

        float dMin = Float.MAX_VALUE;

        for (Cible c : cibles) {

            if (c.visite) {
                continue;
            }

            float d =
                    position.distanceVers(c.x, c.y);

            if (d < dMin) {

                dMin = d;
                meilleure = c;
            }
        }

        return meilleure;
    }

    private float mesurerDistanceCote(float angle) {

        tournerDe(angle);

        Delay.msDelay(150);

        float distance = lireDistanceMediane();

        tournerDe(-angle);

        return distance;
    }

    private boolean distanceMurValide(float d) {

        return !Float.isNaN(d)
                && !Float.isInfinite(d)
                && d > 0.02f
                && d < DISTANCE_MUR_MAX;
    }

    private boolean rejoindreMurLateral(
            float angleCote,
            TrajetDepot trajet) {

        trajet.angleCote = angleCote;
        tournerDe(angleCote);

        mouvement.initialiserEncodeurs();

        long debut = System.currentTimeMillis();
        long dernierUltrason = 0;

        int lecturesProches = 0;

        boolean murAtteint = false;

        mouvement.avancerContinu(VITESSE_COTE);

        while (mouvement.getAvanceCm()
                < DEPLACEMENT_COTE_MAX_CM
                && System.currentTimeMillis() - debut < 30000) {

            long maintenant = System.currentTimeMillis();

            if (maintenant - dernierUltrason
                    >= PERIODE_ULTRASON_MS) {

                dernierUltrason = maintenant;

                float d = capteur.getDistance();

                if (estProche(d)) {
                    lecturesProches++;
                } else {
                    lecturesProches = 0;
                }

                if (lecturesProches >= LECTURES_SECURITE) {

                    mouvement.stoproue();

                    murDetecte = true;

                    break;
                }

                if (distanceMurValide(d)
                        && d <= DISTANCE_MUR_COTE) {

                    murAtteint = true;

                    break;
                }
            }

            Delay.msDelay(5);
        }

        mouvement.stoproue();

        float fait = mouvement.getAvanceCm();

        trajet.distanceCoteCm = fait;
        position.avancer(fait / 100.0f);

        tournerDe(-angleCote);

        if (murDetecte) {

            System.out.println(
                    "OBSTACLE A 15 CM PENDANT LE DEPLACEMENT");

            return false;
        }

        if (!murAtteint) {

            System.out.println("MUR LATERAL NON TROUVE");

            return false;
        }

        return true;
    }

    private boolean avancerJusquALigneBlanche(TrajetDepot trajet) {

        mouvement.initialiserEncodeurs();

        long debut = System.currentTimeMillis();
        long dernierUltrason = 0;

        boolean ligneTrouvee = false;

        int lecturesProches = 0;

        mouvement.avancerContinu(VITESSE_VERS_LIGNE);

        while (mouvement.getAvanceCm()
                < DISTANCE_LIGNE_MAX_CM
                && System.currentTimeMillis() - debut < 45000) {

            long maintenant = System.currentTimeMillis();

            if (maintenant - dernierUltrason
                    >= PERIODE_ULTRASON_MS) {

                dernierUltrason = maintenant;

                float d = capteur.getDistance();

                if (estProche(d)) {
                    lecturesProches++;
                } else {
                    lecturesProches = 0;
                }

                if (lecturesProches >= LECTURES_SECURITE) {

                    mouvement.stoproue();

                    murDetecte = true;

                    break;
                }
            }

            if (capteur.estSurLigneBlanche()) {

                ligneTrouvee = true;

                break;
            }

            Delay.msDelay(20);
        }

        mouvement.stoproue();

        float fait = mouvement.getAvanceCm();

        trajet.distanceLigneCm = fait;
        position.avancer(fait / 100.0f);

        return ligneTrouvee;
    }

    private boolean livrerPalet() {

        System.out.println("LIVRAISON : RECHERCHE D'UN ITINERAIRE");
        dernierTrajetDepot = null;

        float gauche = mesurerDistanceCote(ANGLE_COTE);
        float droite = mesurerDistanceCote(-ANGLE_COTE);

        System.out.println("DISTANCE GAUCHE : " + gauche);
        System.out.println("DISTANCE DROITE : " + droite);

        boolean gaucheValide = distanceMurValide(gauche);
        boolean droiteValide = distanceMurValide(droite);

        if (!gaucheValide && !droiteValide) {
            System.out.println("AUCUN MUR LATERAL DETECTE");
            return false;
        }

        float premierCote = (gaucheValide
                && (!droiteValide || gauche <= droite))
                ? ANGLE_COTE : -ANGLE_COTE;
        float deuxiemeCote = -premierCote;

        TrajetDepot premier = new TrajetDepot(
                position.getX(), position.getY(), position.getCap());

        if (tenterLivraison(premierCote, premier)) {
            dernierTrajetDepot = premier;
            return true;
        }

        if (!annulerTrajetDepot(premier)) {
            System.out.println("IMPOSSIBLE D'ANNULER LE PREMIER TRAJET : MISSION ARRETEE");
            return false;
        }

        System.out.println("PREMIER ITINERAIRE ANNULE : ESSAI DE L'AUTRE COTE");

        TrajetDepot deuxieme = new TrajetDepot(
                position.getX(), position.getY(), position.getCap());

        if (tenterLivraison(deuxiemeCote, deuxieme)) {
            dernierTrajetDepot = deuxieme;
            return true;
        }

        if (!annulerTrajetDepot(deuxieme)) {
            System.out.println("IMPOSSIBLE D'ANNULER LE DEUXIEME TRAJET");
        }

        System.out.println("LES DEUX ITINERAIRES ONT ECHOUE");
        System.out.println("PALET CONSERVE : LIVRAISON NON CONFIRMEE");
        return false;
    }

    private boolean annulerTrajetDepot(TrajetDepot trajet) {

        murDetecte = false;

        if (trajet.distanceLigneCm > 0.5f) {
            float fait = mouvement.reculerCm(
                    trajet.distanceLigneCm, VITESSE_VERS_LIGNE);
            position.avancer(-fait / 100.0f);
            if (fait < trajet.distanceLigneCm - 2.0f) {
                System.out.println("ANNULATION INCOMPLETE SUR LE TRAJET DE LA LIGNE");
                return false;
            }
        }

        if (trajet.distanceCoteCm > 0.5f) {
            tournerDe(trajet.angleCote);
            float fait = mouvement.reculerCm(
                    trajet.distanceCoteCm, VITESSE_COTE);
            position.avancer(-fait / 100.0f);
            tournerDe(-trajet.angleCote);
            if (fait < trajet.distanceCoteCm - 2.0f) {
                System.out.println("ANNULATION INCOMPLETE SUR LE TRAJET LATERAL");
                return false;
            }
        }

        position.restaurer(trajet.xDepart, trajet.yDepart, trajet.capDepart);
        murDetecte = false;
        System.out.println("TRAJET INCOMPLET ANNULE : POSITION ET CAP RESTAURES");
        return true;
    }

    private boolean tenterLivraison(
            float angleCote,
            TrajetDepot trajet) {

        murDetecte = false;
        System.out.println("ESSAI DE LIVRAISON : "
                + (angleCote > 0 ? "GAUCHE" : "DROITE"));

        if (!rejoindreMurLateral(angleCote, trajet)) {
            System.out.println("MUR LATERAL NON ATTEINT : ANNULATION DU TRAJET");
            return false;
        }

        System.out.println("MUR LATERAL ATTEINT");

        if (!avancerJusquALigneBlanche(trajet)) {
            if (murDetecte) {
                System.out.println("OBSTACLE DEVANT : ANNULATION DU TRAJET");
            } else {
                System.out.println("LIGNE BLANCHE NON TROUVEE : ANNULATION DU TRAJET");
            }
            return false;
        }

        System.out.println("LIGNE BLANCHE DETECTEE : DEPOT");
        interdire(position.getX(), position.getY(), RAYON_ZONE_DEPOT);

        mouvement.ouvrirBras(DUREE_BRAS_MS);
        brasOuvert = true;

        float recule = mouvement.reculerCm(
                DEGAGEMENT_DEPOT_CM, VITESSE_DEGAGEMENT);
        trajet.reculDepotCm = recule;
        position.avancer(-recule / 100.0f);

        mouvement.fermerBras(DUREE_BRAS_MS);
        brasOuvert = false;
        murDetecte = false;

        System.out.println("PALET DEPOSE");
        System.out.println("TRAJET ENREGISTRE : cote=" + trajet.distanceCoteCm
                + " cm, ligne=" + trajet.distanceLigneCm
                + " cm, recul depot=" + trajet.reculDepotCm + " cm");
        return true;
    }

    private void fermerBrasApresMur() {

        if (FERMER_BRAS_APRES_MUR && brasOuvert) {

            attendreBras();

            mouvement.fermerBras(DUREE_BRAS_MS);

            brasOuvert = false;
        }
    }
//jj
    private boolean visiterCible(Cible c) {

        murDetecte = false;

        tournerDe(
                position.angleVers(c.x, c.y));

        float dist =
                position.distanceVers(c.x, c.y);

        if (dist < DISTANCE_APPROCHE_MIN) {

            float cm =
                    (DISTANCE_RECUL_CIBLE - dist) * 100.0f;

            float fait = mouvement.reculerCm(
                    cm,
                    VITESSE_RECUL);

            position.avancer(-fait / 100.0f);

        } else if (dist > DISTANCE_TRANSIT + 0.05f) {

            float cm =
                    (dist - DISTANCE_TRANSIT) * 100.0f;

            float fait = avancerSecurise(
                    cm,
                    VITESSE_TRANSIT);

            position.avancer(fait / 100.0f);

            if (murDetecte) {

                System.out.println(
                        "MUR EN CHEMIN : CIBLE ABANDONNEE");

                degagerApresMur();

                return false;
            }
        }

        mouvement.initialiserEncodeurs();

        boolean ok = approcherObjet();

        position.avancer(
                mouvement.getAvanceCm() / 100.0f);

        if (murDetecte) {

            System.out.println(
                    "MUR A 15 CM : CIBLE ABANDONNEE");

            degagerApresMur();

            return false;
        }

        if (!ok) {

            System.out.println(
                    "APPROCHE INCOMPLETE : CIBLE ABANDONNEE");

            return false;
        }

        float net = affinerOrientation();

        if (Float.isNaN(net)) {

            System.out.println(
                    "CENTRE DU PALET NON CONFIRME");

            return false;
        }

        position.tourner(net);

        float d = lireDistanceMediane();

        if (!Float.isNaN(d)
                && d > 0.25f
                && d < 0.45f) {

            position.recaler(c.x, c.y, d);
        }

        System.out.println("CAPTURE");

        mouvement.initialiserEncodeurs();

        boolean capture = capturerPalet();

        position.avancer(
                mouvement.getAvanceCm() / 100.0f);

        if (murDetecte) {

            System.out.println(
                    "OBSTACLE PENDANT LA CAPTURE");

            degagerApresMur();

            return false;
        }

        return capture;
    }

    private boolean tempsEcoule(long debut) {

        if (DUREE_MAX_MS <= 0) {
            return false;
        }

        return System.currentTimeMillis() - debut
                > DUREE_MAX_MS - MARGE_FIN_MS;
    }

    private boolean revenirAuDepart(TrajetDepot trajet) {

        if (trajet == null) {
            System.out.println("AUCUN TRAJET DE DEPOT ENREGISTRE");
            return false;
        }

        System.out.println("RETOUR PAR LE CHEMIN EXACTEMENT INVERSE");
        murDetecte = false;

        if (trajet.reculDepotCm > 0.5f) {
            float fait = avancerSecurise(
                    trajet.reculDepotCm, VITESSE_DEGAGEMENT);
            position.avancer(fait / 100.0f);
            if (murDetecte || fait < trajet.reculDepotCm - 2.0f) {
                System.out.println("RETOUR BLOQUE AVANT LA LIGNE BLANCHE");
                return false;
            }
        }

        if (trajet.distanceLigneCm > 0.5f) {
            float fait = mouvement.reculerCm(
                    trajet.distanceLigneCm, VITESSE_VERS_LIGNE);
            position.avancer(-fait / 100.0f);
            if (fait < trajet.distanceLigneCm - 2.0f) {
                System.out.println("RETOUR INCOMPLET DEPUIS LA LIGNE BLANCHE");
                return false;
            }
        }

        if (trajet.distanceCoteCm > 0.5f) {
            tournerDe(trajet.angleCote);
            float fait = mouvement.reculerCm(
                    trajet.distanceCoteCm, VITESSE_COTE);
            position.avancer(-fait / 100.0f);
            tournerDe(-trajet.angleCote);
            if (fait < trajet.distanceCoteCm - 2.0f) {
                System.out.println("RETOUR INCOMPLET SUR LE TRAJET LATERAL");
                return false;
            }
        }

        position.restaurer(trajet.xDepart, trajet.yDepart, trajet.capDepart);
        murDetecte = false;
        dernierTrajetDepot = null;

        System.out.println("POINT DE RAMASSAGE RETROUVE");
        System.out.println("ORIENTATION INITIALE RETROUVEE : " + trajet.capDepart);
        System.out.println("NOUVEAU SCAN LOCAL POSSIBLE");
        return true;
    }

    public int ramasserTout() {

        long debut = System.currentTimeMillis();

        position = new Position();

        zonesInterdites.clear();

        int livres = 0;
        int echecsConsecutifs = 0;
        int nbScans = 0;

        boolean arret = false;

        while (!arret
                && livres < NB_PALETS_MAX
                && nbScans < SCANS_MAX
                && !tempsEcoule(debut)) {

            nbScans++;

            System.out.println(
                    "SCAN " + nbScans);

            ArrayList<Mesure> mesures = scanner();

            sauvegarder(mesures);

            ArrayList<Mesure> candidats =
                    DetectPalets.trouverTous(mesures);

            ArrayList<Cible> cibles =
                    construireCibles(candidats);

            System.out.println(
                    "CANDIDATS : " + cibles.size());

            if (cibles.isEmpty()) {

                System.out.println("PLUS RIEN");

                break;
            }

            Cible c = plusProche(cibles);

            while (c != null && !arret) {

                if (livres >= NB_PALETS_MAX
                        || tempsEcoule(debut)) {

                    arret = true;

                    break;
                }

                c.visite = true;

                if (visiterCible(c)) {

                    echecsConsecutifs = 0;

                    System.out.println("PALET PRIS");

                    float reculCapture = mouvement.reculerCm(
                            RECUL_APRES_CAPTURE_CM,
                            VITESSE_RECUL);

                    position.avancer(-reculCapture / 100.0f);

                    System.out.println(
                            "RECUL APRES CAPTURE : " + reculCapture + " CM");

                    if (livrerPalet()) {

                        livres++;

                        System.out.println(
                                "LIVRES : " + livres);

                        if (livres < NB_PALETS_MAX) {

                            if (!revenirAuDepart(dernierTrajetDepot)) {
                                arret = true;
                            }
                        }

                        break;

                    } else {

                        System.out.println(
                                "MISSION ARRETEE : DEPOT NON CONFIRME");

                        arret = true;
                    }

                } else {

                    echecsConsecutifs++;

                    interdire(
                            c.x,
                            c.y,
                            RAYON_ZONE_ECHEC);

                    if (murDetecte) {

                        System.out.println(
                                "MUR SANS PALET : CIBLE ABANDONNEE");

                        fermerBrasApresMur();

                    } else {

                        System.out.println(
                                "CAPTURE OU APPROCHE RATEE : SUIVANT");
                    }

                    if (echecsConsecutifs >= ECHECS_MAX) {

                        System.out.println(
                                "TROP D'ECHECS");

                        arret = true;
                    }
                }

                c = plusProche(cibles);
            }
        }

        System.out.println(
                "FIN : " + livres + " PALET(S)");

        return livres;
    }

    public void fermer() {

        mouvement.stoproue();

        attendreBras();

        mouvement.fermer();

        capteur.fermer();
    }
}

