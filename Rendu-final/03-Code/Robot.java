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

    // Degrés dont les roues tournent pour que le robot fasse un tour complet
    private static final float ANGLE_TOUR_COMPLET = 825.0f;

    // Vitesses utilisées pour s'approcher d'un palet et pour reculer
    private static final int VITESSE_APPROCHE = 400;
    private static final int VITESSE_RECUL = 400;

    // Distance (en m) à laquelle on arrête d'avancer vers l'objet
    private static final float DISTANCE_APPROCHE_MAX = 0.35f;
    // Au-delà de cette distance (en m), on utilise la vitesse rapide
    private static final float DISTANCE_LENTE = 0.45f;
    private static final int VITESSE_APPROCHE_RAPIDE = 400;
    // Temps maximum pour l'approche, pour ne pas rester bloqué
    private static final long TIMEOUT_APPROCHE_MS = 150000;

    // Largeur (en degrés) du balayage précis et du scan de départ
    private static final int LARGEUR_BALAYAGE = 80;
    private static final int LARGEUR_SCAN_INITIAL = 160;

    // Vitesses de rotation : lente pour être précis, moyenne pour s'orienter
    private static final int VITESSE_ROTATION_FINE = 200;
    private static final int VITESSE_ORIENTATION = 300;

    // Petite correction (en degrés) appliquée à l'angle trouvé par le scan
    private static final float CORRECTION_ANGLE = 3.0f;

    // Réglages du bras : durée maximale, vitesse et temps maximum de la capture
    private static final int DUREE_BRAS_MS = 10000;
    private static final int VITESSE_CAPTURE = 400;
    private static final long TIMEOUT_CAPTURE_MS = 15000;
    // Paramètres de détection des obstacles et de sécurité ultrasonore.

    // En dessous de cette distance (en m), on considère qu'il y a un mur
    private static final float DISTANCE_OBSTACLE = 0.15f;
    // Nombre de dernières mesures gardées en mémoire pendant la capture
    private static final int FENETRE_OBSTACLE = 5;
    // Nombre de mesures proches nécessaires pour conclure à un obstacle
    private static final int LECTURES_OBSTACLE = 2;
    // Temps (en ms) entre deux mesures du capteur ultrason
    private static final long PERIODE_ULTRASON_MS = 40;

    // Vitesse et distance (en m) utilisées pour aller vers une cible
    private static final int VITESSE_TRANSIT = 400;
    private static final float DISTANCE_TRANSIT = 0.50f;

    // Si on est plus près que ça (en m) d'un palet, on recule avant de l'approcher
    private static final float DISTANCE_APPROCHE_MIN = 0.33f;
    // Distance (en m) à laquelle on se remet après ce recul
    private static final float DISTANCE_RECUL_CIBLE = 0.40f;
    // Nombre de mesures proches d'affilée pour être sûr de la présence d'un mur
    private static final int LECTURES_SECURITE = 2;

    // Distance (en cm) et vitesse pour reculer après avoir touché un mur
    private static final float DEGAGEMENT_CM = 10.0f;
    private static final int VITESSE_DEGAGEMENT = 400;

    // Indique si on referme le bras après un mur
    private static final boolean FERMER_BRAS_APRES_MUR = false;
    // Paramètres utilisés pour rejoindre un mur latéral et la ligne de dépôt.

    // Angle (en degrés) dont on tourne pour aller vers le mur du côté
    private static final float ANGLE_COTE = 90.0f;
    // Distance (en m) à laquelle on considère qu'on a atteint le mur latéral
    private static final float DISTANCE_MUR_COTE = 0.25f;
    // Un mur plus loin que ça (en m) n'est pas pris en compte
    private static final float DISTANCE_MUR_MAX = 2.50f;
    // Déplacement maximum (en cm) vers le mur latéral
    private static final float DEPLACEMENT_COTE_MAX_CM = 250.0f;

    private static final int VITESSE_COTE = 400;

    // Distance maximum (en cm) pour chercher la ligne blanche
    private static final float DISTANCE_LIGNE_MAX_CM = 400.0f;

    private static final int VITESSE_VERS_LIGNE = 600;
    // Recul (en cm) après avoir déposé le palet
    private static final float DEGAGEMENT_DEPOT_CM = 20.0f;

    // Petit recul (en cm) juste après avoir attrapé un palet
    private static final float RECUL_APRES_CAPTURE_CM = 3.0f;

    // Rayons (en m) des zones à éviter : autour du dépôt et autour d'un échec
    private static final float RAYON_ZONE_DEPOT = 0.45f;
    private static final float RAYON_ZONE_ECHEC = 0.25f;
    // Limites de la mission : nombre de palets, durée, scans et échecs autorisés.

    private static final int NB_PALETS_MAX = 9;
    // Durée totale de la mission : 300 000 ms = 5 minutes
    private static final long DUREE_MAX_MS = 300000;
    // On arrête de chercher de nouveaux palets 70 s avant la fin
    private static final long MARGE_FIN_MS = 70000;

    // Nombre d'échecs d'affilée avant d'arrêter la mission
    private static final int ECHECS_MAX = 3;

    private static final int SCANS_MAX = NB_PALETS_MAX;

    // Si true, le robot s'oriente vers le palet puis s'arrête (pour faire des tests)
    private static final boolean TEST_ORIENTATION_SEULE = false;
    // Représente une cible détectée sur le terrain avec ses coordonnées.
    private static class Cible {
        float x;
        float y;
        // Devient true quand le robot a déjà essayé d'aller à cette cible
        boolean visite;

        Cible(float x, float y) {
            this.x = x;
            this.y = y;
            this.visite = false;
        }
    }
    // Mémorise les informations nécessaires pour annuler ou inverser un trajet de livraison.
    private static class TrajetDepot {
        // Position et cap au départ du trajet (final : ils ne changent plus)
        final float xDepart;
        final float yDepart;
        final float capDepart;
        // Angle choisi pour aller vers le mur (gauche ou droite)
        float angleCote;
        // Distances faites pendant chaque étape du trajet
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

    // Les trois objets qui gèrent les capteurs, les moteurs et la position
    private Capteur capteur;
    private Mouvement mouvement;
    private Position position;

    // Numéro du scan, utilisé pour nommer les fichiers de sauvegarde
    private int numeroScan = 0;
    // Thread qui permet d'ouvrir le bras pendant que le robot fait autre chose
    private Thread threadBras;
    private boolean brasOuvert = false;
    // Devient true quand un mur ou un obstacle est détecté
    private boolean murDetecte = false;
    // Liste des zones déjà testées ou présentant un échec, à éviter ensuite.
    // Chaque zone est { x, y, rayon }
    private ArrayList<float[]> zonesInterdites =
            new ArrayList<float[]>();
    // Initialise les composants principaux du robot : capteurs, moteurs et position.
    public Robot() {
        capteur = new Capteur();
        mouvement = new Mouvement();
        position = new Position();
    }

    // Ramène un angle entre -180 et 180 degrés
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

        // On tourne à droite de la moitié du scan pour partir du bord droit
        mouvement.tournerDroiteDegres(
                LARGEUR_SCAN_INITIAL / 2.0f,
                ANGLE_TOUR_COMPLET,
                VITESSE_ROTATION_FINE);

        // On repart de 0 et on commence à tourner vers la gauche
        mouvement.initialiserEncodeurs();
        mouvement.demarrerRotationScan();

        // Rotation totale des roues pour couvrir tout le scan
        float cibleTotale =
                LARGEUR_SCAN_INITIAL * ANGLE_TOUR_COMPLET / 360.0f;

        // Une mesure par degré, de -80 à +80
        for (int k = 0; k <= LARGEUR_SCAN_INITIAL; k++) {

            // Rotation des roues correspondant à k degrés du robot
            float cible =
                    k * ANGLE_TOUR_COMPLET / 360.0f;

            // On attend d'avoir tourné assez
            while (mouvement.getRotationScan() < cible) {
                Delay.msDelay(2);
            }

            // Petite pause pour que la mesure soit stable
            Delay.msDelay(10);

            float distance = capteur.getDistance();
            float angle = -LARGEUR_SCAN_INITIAL / 2.0f + k;

            // On range la mesure avec son angle
            mesures.add(new Mesure(angle, distance));
        }

        // On finit la rotation, puis on arrête
        while (mouvement.getRotationScan() < cibleTotale) {
            Delay.msDelay(2);
        }

        mouvement.arreterRotationScan();

        // On se remet face à l'avant (la moitié du scan vers la droite)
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

        // Rotation totale des roues pour tout le balayage
        float cibleTotale =
                LARGEUR_BALAYAGE
                * ANGLE_TOUR_COMPLET / 360.0f;

        mouvement.initialiserEncodeurs();

        // On choisit le sens de rotation
        if (versGauche) {
            mouvement.demarrerRotationScan();
        } else {
            mouvement.demarrerRotationScanDroite();
        }

        // Une mesure par degré
        for (int k = 0; k <= LARGEUR_BALAYAGE; k++) {

            float cible =
                    k * ANGLE_TOUR_COMPLET / 360.0f;

            while (mouvement.getRotationScan() < cible) {
                Delay.msDelay(2);
            }

            Delay.msDelay(10);

            float distance = capteur.getDistance();

            // L'angle augmente vers la gauche et diminue vers la droite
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
    // Renvoie l'angle du centre, ou NaN si on n'a rien trouvé de fiable
    private float affinerOrientation() {

        float demi = LARGEUR_BALAYAGE / 2.0f;

        // On se place au bord droit de la zone à balayer
        mouvement.tournerDroiteDegres(
                demi,
                ANGLE_TOUR_COMPLET,
                VITESSE_ROTATION_FINE);

        // Premier balayage : de la droite vers la gauche
        ArrayList<Mesure> passeGauche =
                balayerFin(true, -demi);

        sauvegarder(passeGauche);

        // Deuxième balayage : de la gauche vers la droite
        ArrayList<Mesure> passeDroite =
                balayerFin(false, demi);

        sauvegarder(passeDroite);

        // Centre de l'objet trouvé dans chaque balayage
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

        // Aucun centre trouvé : on revient face à l'avant et on abandonne
        if (Float.isNaN(c1) && Float.isNaN(c2)) {

            System.out.println(
                    "AUCUN CENTRE FIABLE DETECTE");

            mouvement.tournerGaucheDegres(
                    demi,
                    ANGLE_TOUR_COMPLET,
                    VITESSE_ROTATION_FINE);

            return Float.NaN;

        // Un seul centre valide : on garde celui-là
        } else if (Float.isNaN(c1)) {

            cible = c2;

        } else if (Float.isNaN(c2)) {

            cible = c1;

        // Les deux sont valides : on fait la moyenne
        } else {

            cible = (c1 + c2) / 2.0f;
        }

        System.out.println(
                "CENTRE FINAL : " + cible);

        // Le robot est tourné de "demi" vers la droite, donc on en tient compte
        float delta = cible + demi;

        // On tourne seulement si l'écart est assez grand (plus de 0,1°)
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

    // Mesure la distance plusieurs fois et renvoie la valeur du milieu (médiane)
    // pour éviter qu'une mesure fausse nous trompe
    private float lireDistanceMediane() {

        float[] valeurs = new float[3];
        int nb = 0;

        // On essaie jusqu'à 5 fois pour obtenir 3 mesures valides
        for (int i = 0; i < 5 && nb < 3; i++) {

            float d = capteur.getDistance();

            // On garde seulement les vraies valeurs
            if (!Float.isNaN(d)
                    && !Float.isInfinite(d)) {

                valeurs[nb] = d;
                nb++;
            }

            Delay.msDelay(30);
        }

        // Aucune mesure valide
        if (nb == 0) {
            return Float.NaN;
        }

        // On trie et on prend la valeur du milieu
        java.util.Arrays.sort(valeurs, 0, nb);

        return valeurs[nb / 2];
    }

    // Renvoie true si la distance est assez petite pour être un mur tout proche
    private boolean estProche(float d) {

        return !Float.isNaN(d)
                && !Float.isInfinite(d)
                && d > 0.02f
                && d <= DISTANCE_OBSTACLE;
    }

    // Avance vers l'objet détecté jusqu'à être assez près
    // Renvoie true si on est arrivé, false s'il y a eu un problème
    private boolean approcherObjet() {

        float distance = lireDistanceMediane();

        // Si on ne peut pas lire la distance, on n'avance pas
        if (Float.isNaN(distance)) {
            System.out.println(
                    "DISTANCE ILLISIBLE, PAS D'APPROCHE");
            return false;
        }

        System.out.println(
                "DISTANCE AVANT APPROCHE : " + distance);

        // Déjà collé à un mur : on s'arrête
        if (estProche(distance)) {

            mouvement.stoproue();
            murDetecte = true;

            System.out.println(
                    "MUR DETECTE AVANT APPROCHE");

            return false;
        }

        // Déjà assez près : pas besoin d'avancer
        if (distance <= DISTANCE_APPROCHE_MAX) {

            System.out.println("DEJA ASSEZ PROCHE");

            return true;
        }

        // Variables de suivi pendant l'approche
        int vitesseCourante = 0;
        int lecturesInvalides = 0;
        int lecturesMur = 0;

        long debut = System.currentTimeMillis();

        // On avance tant que le temps maximum n'est pas dépassé
        while (System.currentTimeMillis() - debut
                < TIMEOUT_APPROCHE_MS) {

            distance = capteur.getDistance();

            // Mesure invalide : on la compte, et au bout de 10 on abandonne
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

            // On compte les mesures proches d'affilée pour détecter un mur
            if (estProche(distance)) {
                lecturesMur++;
            } else {
                lecturesMur = 0;
            }

            // Assez de mesures proches : c'est un mur, on s'arrête
            if (lecturesMur >= LECTURES_SECURITE) {

                mouvement.stoproue();
                murDetecte = true;

                System.out.println(
                        "MUR DETECTE A 15 CM");

                return false;
            }

            // Assez près de l'objet : on s'arrête, c'est réussi
            if (distance <= DISTANCE_APPROCHE_MAX) {

                mouvement.stoproue();

                Delay.msDelay(200);

                System.out.println(
                        "PROCHE DE L'OBJET : " + distance);

                return true;
            }

            // Vitesse rapide si l'objet est encore loin
            int vitesse = distance > DISTANCE_LENTE
                    ? VITESSE_APPROCHE_RAPIDE
                    : VITESSE_APPROCHE;

            // On ne relance les moteurs que si la vitesse change
            if (vitesse != vitesseCourante) {

                mouvement.avancerContinu(vitesse);

                vitesseCourante = vitesse;
            }

            Delay.msDelay(30);
        }

        // Temps dépassé : on s'arrête et on abandonne
        mouvement.stoproue();

        System.out.println("APPROCHE TROP LONGUE");

        return false;
    }

    // Avance d'une distance donnée en surveillant les murs avec le capteur ultrason
    // Renvoie la distance réellement parcourue (en cm)
    private float avancerSecurise(
            float cm,
            int vitesse) {

        mouvement.initialiserEncodeurs();

        // Temps maximum avec de la marge (+ 2 secondes)
        long limite =
                (long) (cm * 30000.0f / vitesse) + 2000;

        long debut = System.currentTimeMillis();
        long dernierUltrason = 0;

        int lecturesProches = 0;

        mouvement.avancerContinu(vitesse);

        // On avance tant qu'on n'a pas fait la distance et que le temps n'est pas fini
        while (mouvement.getAvanceCm() < cm
                && System.currentTimeMillis() - debut
                < limite) {

            long maintenant = System.currentTimeMillis();

            // On ne mesure que toutes les 40 ms
            if (maintenant - dernierUltrason
                    >= PERIODE_ULTRASON_MS) {

                dernierUltrason = maintenant;

                float d = capteur.getDistance();

                if (estProche(d)) {
                    lecturesProches++;
                } else {
                    lecturesProches = 0;
                }

                // Mur détecté : on s'arrête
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

    // Enregistre les mesures dans un fichier CSV (un fichier par scan)
    private void sauvegarder(
            ArrayList<Mesure> mesures) {

        numeroScan++;

        try {

            // Le nom du fichier contient le numéro du scan : scan1.csv, scan2.csv...
            FileWriter writer =
                    new FileWriter("scan" + numeroScan + ".csv");

            writer.write("Angle;Distance\n");

            // Une ligne par mesure
            for (Mesure m : mesures) {

                writer.write(
                        m.getAngle() + ";"
                        + m.getDistance() + "\n");
            }

            writer.close();

        // Si l'écriture échoue, on affiche l'erreur sans arrêter le programme
        } catch (IOException e) {

            System.out.println(
                    "Erreur sauvegarde : " + e.getMessage());
        }
    }

    // Tourne le robot vers l'angle donné (après la petite correction)
    private void orienter(float angle) {

        angle = normaliserAngleSigne(angle - CORRECTION_ANGLE);

        // Positif : vers la gauche, négatif : vers la droite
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

    // Ouvre le bras dans un thread, pour que le robot puisse faire autre chose en même temps
    private void ouvrirBrasEnParallele() {

        // Si le bras est déjà ouvert, il n'y a rien à faire
        if (brasOuvert) {
            threadBras = null;
            return;
        }

        brasOuvert = true;

        // On crée un thread qui ouvre le bras
        threadBras = new Thread(new Runnable() {

            public void run() {
                mouvement.ouvrirBras(DUREE_BRAS_MS);
            }
        });

        threadBras.start();
    }

    // Attend que le thread du bras ait fini son travail
    private void attendreBras() {

        if (threadBras != null) {

            try {
                // join() fait attendre jusqu'à la fin du thread
                threadBras.join();

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
            }
        }
    }

    // Avance vers le palet, le saisit avec le bras et renvoie true si c'est réussi
    private boolean capturerPalet() {

        murDetecte = false;

        // On ouvre le bras, et on attend qu'il soit bien ouvert
        ouvrirBrasEnParallele();

        attendreBras();
        Delay.msDelay(1000);

        mouvement.avancerContinu(VITESSE_CAPTURE);

        boolean touche = false;
        boolean obstacle = false;

        float distanceMur = Float.NaN;

        // Mémoire des dernières mesures : true = mesure proche
        boolean[] fenetre =
                new boolean[FENETRE_OBSTACLE];

        int indice = 0;

        long dernierUltrason = 0;
        long debut = System.currentTimeMillis();

        // On avance jusqu'au contact, à un obstacle ou à la fin du temps
        while (System.currentTimeMillis() - debut
                < TIMEOUT_CAPTURE_MS) {

            // Le capteur tactile touche le palet : c'est bon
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

                // On range le résultat dans la mémoire (qui se remplit en boucle)
                fenetre[indice] = proche;

                indice = (indice + 1) % fenetre.length;

                if (proche) {
                    distanceMur = d;
                }

                // On compte combien de mesures proches il y a dans la mémoire
                int nbProches = 0;

                for (int k = 0; k < fenetre.length; k++) {

                    if (fenetre[k]) {
                        nbProches++;
                    }
                }

                // Assez de mesures proches : c'est un obstacle
                if (nbProches >= LECTURES_OBSTACLE) {

                    obstacle = true;
                    break;
                }
            }

            Delay.msDelay(10);
        }

        mouvement.stoproue();

        // Obstacle ou mur : on referme le bras et on abandonne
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

        // Dans les autres cas, on referme le bras
        attendreBras();

        mouvement.fermerBras(DUREE_BRAS_MS);

        brasOuvert = false;

        // Pas de contact : on n'a rien attrapé
        if (!touche) {

            System.out.println("PAS DE CONTACT");

            return false;
        }

        Delay.msDelay(200);

        // On vérifie si le palet est toujours en contact avec le capteur
        System.out.println(
                capteur.estTouche()
                ? "PALET TENU"
                : "PALET SAISI");

        return true;
    }

    // Version simple : un scan, puis on va chercher le palet le plus proche
    public boolean chercherEtPrendre() {

        System.out.println("DEBUT DU SCAN FRONTAL (-80 A +80)");

        ArrayList<Mesure> mesures = scanner();

        sauvegarder(mesures);

        System.out.println("SCAN FRONTAL TERMINE");

        // On cherche le palet le plus proche dans les mesures
        Mesure candidat = DetectPalets.trouver(mesures);

        if (candidat == null) {

            System.out.println("AUCUN OBJET TROUVE");

            return false;
        }

        System.out.println(
                "CANDIDAT : " + candidat.getDistance()
                + " m A " + candidat.getAngle() + " degres");

        // On se tourne vers le palet
        orienter(candidat.getAngle());

        // Mode test : on affiche les valeurs et on s'arrête là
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

        // Si c'est un mur, on recule et on abandonne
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

        // On se met bien en face du palet avant de le capturer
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

    // Recule un peu après avoir touché un mur
    private void degagerApresMur() {

        mouvement.stoproue();

        float recule = mouvement.reculerCm(
                DEGAGEMENT_CM,
                VITESSE_DEGAGEMENT);

        // On met à jour la position (recul = déplacement négatif, converti en m)
        position.avancer(-recule / 100.0f);

        System.out.println(
                "RECUL APRES MUR : " + recule + " CM");
    }

    // Tourne le robot d'un angle donné et met à jour son cap
    private void tournerDe(float rel) {

        // Positif : gauche, négatif : droite (en dessous de 0,5° on ne tourne pas)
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

    // Ajoute une zone à éviter (un cercle de centre x, y et de rayon donné)
    private void interdire(
            float x,
            float y,
            float rayon) {

        zonesInterdites.add(
                new float[] { x, y, rayon });
    }

    // Renvoie true si le point est dans une zone interdite
    private boolean estInterdit(float x, float y) {

        for (float[] z : zonesInterdites) {

            float dx = x - z[0];
            float dy = y - z[1];

            // Distance au centre de la zone plus petite que son rayon : on est dedans
            if (Math.sqrt(dx * dx + dy * dy) < z[2]) {
                return true;
            }
        }

        return false;
    }

    // Transforme les mesures (angle, distance) en cibles avec des coordonnées x, y
    private ArrayList<Cible> construireCibles(
            ArrayList<Mesure> candidats) {

        ArrayList<Cible> cibles =
                new ArrayList<Cible>();

        for (Mesure m : candidats) {

            // Angle absolu du palet = cap du robot + angle de la mesure
            double a = Math.toRadians(
                    position.getCap()
                    + m.getAngle()
                    - CORRECTION_ANGLE);

            // cos et sin donnent les coordonnées du palet à partir du robot
            float x = position.getX()
                    + (float) (
                    m.getDistance() * Math.cos(a));

            float y = position.getY()
                    + (float) (
                    m.getDistance() * Math.sin(a));

            // On garde la cible seulement si elle n'est pas dans une zone interdite
            if (!estInterdit(x, y)) {

                cibles.add(new Cible(x, y));
            }
        }

        return cibles;
    }

    // Renvoie la cible non visitée la plus proche du robot (null s'il n'y en a plus)
    private Cible plusProche(
            ArrayList<Cible> cibles) {

        Cible meilleure = null;

        float dMin = Float.MAX_VALUE;

        for (Cible c : cibles) {

            // On ignore les cibles déjà essayées
            if (c.visite) {
                continue;
            }

            float d =
                    position.distanceVers(c.x, c.y);

            // On garde la plus petite distance
            if (d < dMin) {

                dMin = d;
                meilleure = c;
            }
        }

        return meilleure;
    }

    // Mesure la distance d'un côté du robot, puis se remet face à l'avant
    private float mesurerDistanceCote(float angle) {

        tournerDe(angle);

        Delay.msDelay(150);

        float distance = lireDistanceMediane();

        tournerDe(-angle);

        return distance;
    }

    // Renvoie true si la distance mesurée peut correspondre à un mur latéral
    private boolean distanceMurValide(float d) {

        return !Float.isNaN(d)
                && !Float.isInfinite(d)
                && d > 0.02f
                && d < DISTANCE_MUR_MAX;
    }

    // Se tourne vers un côté et avance jusqu'au mur
    // Renvoie true si le mur est atteint
    private boolean rejoindreMurLateral(
            float angleCote,
            TrajetDepot trajet) {

        // On note l'angle dans le trajet pour pouvoir revenir ensuite
        trajet.angleCote = angleCote;
        tournerDe(angleCote);

        mouvement.initialiserEncodeurs();

        long debut = System.currentTimeMillis();
        long dernierUltrason = 0;

        int lecturesProches = 0;

        boolean murAtteint = false;

        mouvement.avancerContinu(VITESSE_COTE);

        // On avance jusqu'à la distance max ou 30 secondes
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

                // Obstacle trop proche (15 cm) : on s'arrête
                if (lecturesProches >= LECTURES_SECURITE) {

                    mouvement.stoproue();

                    murDetecte = true;

                    break;
                }

                // On est assez près du mur latéral : c'est réussi
                if (distanceMurValide(d)
                        && d <= DISTANCE_MUR_COTE) {

                    murAtteint = true;

                    break;
                }
            }

            Delay.msDelay(5);
        }

        mouvement.stoproue();

        // On enregistre la distance faite, pour pouvoir revenir en arrière
        float fait = mouvement.getAvanceCm();

        trajet.distanceCoteCm = fait;
        position.avancer(fait / 100.0f);

        // On se remet dans la direction d'origine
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

    // Avance le long du mur jusqu'à détecter la ligne blanche
    // Renvoie true si la ligne est trouvée
    private boolean avancerJusquALigneBlanche(TrajetDepot trajet) {

        mouvement.initialiserEncodeurs();

        long debut = System.currentTimeMillis();
        long dernierUltrason = 0;

        boolean ligneTrouvee = false;

        int lecturesProches = 0;

        mouvement.avancerContinu(VITESSE_VERS_LIGNE);

        // On avance jusqu'à la distance max ou 45 secondes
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

                // Obstacle devant : on s'arrête
                if (lecturesProches >= LECTURES_SECURITE) {

                    mouvement.stoproue();

                    murDetecte = true;

                    break;
                }
            }

            // Le capteur de couleur voit la ligne blanche : on s'arrête
            if (capteur.estSurLigneBlanche()) {

                ligneTrouvee = true;

                break;
            }

            Delay.msDelay(20);
        }

        mouvement.stoproue();

        // On enregistre la distance faite dans le trajet
        float fait = mouvement.getAvanceCm();

        trajet.distanceLigneCm = fait;
        position.avancer(fait / 100.0f);

        return ligneTrouvee;
    }

    // Amène le palet à la ligne de dépôt (côté gauche ou droit selon le mur le plus proche)
    // Renvoie true si le palet est déposé
    private boolean livrerPalet() {

        System.out.println("LIVRAISON : RECHERCHE D'UN ITINERAIRE");
        dernierTrajetDepot = null;

        // On mesure la distance aux murs de chaque côté
        float gauche = mesurerDistanceCote(ANGLE_COTE);
        float droite = mesurerDistanceCote(-ANGLE_COTE);

        System.out.println("DISTANCE GAUCHE : " + gauche);
        System.out.println("DISTANCE DROITE : " + droite);

        boolean gaucheValide = distanceMurValide(gauche);
        boolean droiteValide = distanceMurValide(droite);

        // Aucun mur trouvé : on ne peut pas livrer
        if (!gaucheValide && !droiteValide) {
            System.out.println("AUCUN MUR LATERAL DETECTE");
            return false;
        }

        // On essaie d'abord le côté du mur le plus proche
        float premierCote = (gaucheValide
                && (!droiteValide || gauche <= droite))
                ? ANGLE_COTE : -ANGLE_COTE;
        float deuxiemeCote = -premierCote;

        // On note la position de départ pour pouvoir y revenir
        TrajetDepot premier = new TrajetDepot(
                position.getX(), position.getY(), position.getCap());

        if (tenterLivraison(premierCote, premier)) {
            dernierTrajetDepot = premier;
            return true;
        }

        // Échec : on annule le trajet pour revenir au point de départ
        if (!annulerTrajetDepot(premier)) {
            System.out.println("IMPOSSIBLE D'ANNULER LE PREMIER TRAJET : MISSION ARRETEE");
            return false;
        }

        System.out.println("PREMIER ITINERAIRE ANNULE : ESSAI DE L'AUTRE COTE");

        // Deuxième essai, de l'autre côté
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

    // Annule un trajet de livraison en refaisant le chemin à l'envers
    // Renvoie true si le robot est bien revenu au départ
    private boolean annulerTrajetDepot(TrajetDepot trajet) {

        murDetecte = false;

        // D'abord on recule de la distance faite vers la ligne
        if (trajet.distanceLigneCm > 0.5f) {
            float fait = mouvement.reculerCm(
                    trajet.distanceLigneCm, VITESSE_VERS_LIGNE);
            position.avancer(-fait / 100.0f);
            // Si on a reculé beaucoup moins que prévu, l'annulation a échoué
            if (fait < trajet.distanceLigneCm - 2.0f) {
                System.out.println("ANNULATION INCOMPLETE SUR LE TRAJET DE LA LIGNE");
                return false;
            }
        }

        // Ensuite on recule de la distance faite vers le mur latéral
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

        // On remet la position et le cap du départ (pour corriger les petites erreurs)
        position.restaurer(trajet.xDepart, trajet.yDepart, trajet.capDepart);
        murDetecte = false;
        System.out.println("TRAJET INCOMPLET ANNULE : POSITION ET CAP RESTAURES");
        return true;
    }

    // Essaie de livrer le palet en passant par un côté donné
    // Renvoie true si le palet est déposé
    private boolean tenterLivraison(
            float angleCote,
            TrajetDepot trajet) {

        murDetecte = false;
        System.out.println("ESSAI DE LIVRAISON : "
                + (angleCote > 0 ? "GAUCHE" : "DROITE"));

        // Étape 1 : rejoindre le mur latéral
        if (!rejoindreMurLateral(angleCote, trajet)) {
            System.out.println("MUR LATERAL NON ATTEINT : ANNULATION DU TRAJET");
            return false;
        }

        System.out.println("MUR LATERAL ATTEINT");

        // Étape 2 : avancer jusqu'à la ligne blanche
        if (!avancerJusquALigneBlanche(trajet)) {
            if (murDetecte) {
                System.out.println("OBSTACLE DEVANT : ANNULATION DU TRAJET");
            } else {
                System.out.println("LIGNE BLANCHE NON TROUVEE : ANNULATION DU TRAJET");
            }
            return false;
        }

        System.out.println("LIGNE BLANCHE DETECTEE : DEPOT");
        // On marque la zone de dépôt pour ne pas y chercher de palets ensuite
        interdire(position.getX(), position.getY(), RAYON_ZONE_DEPOT);

        // Étape 3 : on ouvre le bras pour lâcher le palet
        mouvement.ouvrirBras(DUREE_BRAS_MS);
        brasOuvert = true;

        // Étape 4 : on recule pour laisser le palet sur la ligne
        float recule = mouvement.reculerCm(
                DEGAGEMENT_DEPOT_CM, VITESSE_DEGAGEMENT);
        trajet.reculDepotCm = recule;
        position.avancer(-recule / 100.0f);

        // Étape 5 : on referme le bras
        mouvement.fermerBras(DUREE_BRAS_MS);
        brasOuvert = false;
        murDetecte = false;

        System.out.println("PALET DEPOSE");
        System.out.println("TRAJET ENREGISTRE : cote=" + trajet.distanceCoteCm
                + " cm, ligne=" + trajet.distanceLigneCm
                + " cm, recul depot=" + trajet.reculDepotCm + " cm");
        return true;
    }

    // Referme le bras après un mur, seulement si ce réglage est activé
    private void fermerBrasApresMur() {

        if (FERMER_BRAS_APRES_MUR && brasOuvert) {

            attendreBras();

            mouvement.fermerBras(DUREE_BRAS_MS);

            brasOuvert = false;
        }
    }

    // Va jusqu'à une cible, s'oriente et essaie de capturer le palet
    // Renvoie true si le palet est attrapé
    private boolean visiterCible(Cible c) {

        murDetecte = false;

        // On se tourne vers la cible
        tournerDe(
                position.angleVers(c.x, c.y));

        float dist =
                position.distanceVers(c.x, c.y);

        if (dist < DISTANCE_APPROCHE_MIN) {

            // Trop près du palet : on recule pour avoir la bonne distance
            float cm =
                    (DISTANCE_RECUL_CIBLE - dist) * 100.0f;

            float fait = mouvement.reculerCm(
                    cm,
                    VITESSE_RECUL);

            position.avancer(-fait / 100.0f);

        } else if (dist > DISTANCE_TRANSIT + 0.05f) {

            // Trop loin : on avance (avec surveillance des murs) jusqu'à 50 cm de la cible
            float cm =
                    (dist - DISTANCE_TRANSIT) * 100.0f;

            float fait = avancerSecurise(
                    cm,
                    VITESSE_TRANSIT);

            position.avancer(fait / 100.0f);

            // Mur sur le chemin : on abandonne cette cible
            if (murDetecte) {

                System.out.println(
                        "MUR EN CHEMIN : CIBLE ABANDONNEE");

                degagerApresMur();

                return false;
            }
        }

        mouvement.initialiserEncodeurs();

        // On finit de s'approcher avec le capteur ultrason
        boolean ok = approcherObjet();

        // On met à jour la position avec la distance parcourue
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

        // On se centre bien en face du palet
        float net = affinerOrientation();

        if (Float.isNaN(net)) {

            System.out.println(
                    "CENTRE DU PALET NON CONFIRME");

            return false;
        }

        position.tourner(net);

        float d = lireDistanceMediane();

        // Si la distance mesurée est cohérente, on corrige la position du robot
        if (!Float.isNaN(d)
                && d > 0.25f
                && d < 0.45f) {

            position.recaler(c.x, c.y, d);
        }

        System.out.println("CAPTURE");

        mouvement.initialiserEncodeurs();

        boolean capture = capturerPalet();

        // On met à jour la position avec la distance avancée pendant la capture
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

    // Renvoie true s'il ne reste plus assez de temps pour continuer la mission
    private boolean tempsEcoule(long debut) {

        // Si la durée max est désactivée (0 ou moins), le temps n'est jamais écoulé
        if (DUREE_MAX_MS <= 0) {
            return false;
        }

        // On s'arrête un peu avant la fin (marge de sécurité)
        return System.currentTimeMillis() - debut
                > DUREE_MAX_MS - MARGE_FIN_MS;
    }

    // Revient au point de ramassage en refaisant le trajet de livraison à l'envers
    // Renvoie true si le robot est bien revenu
    private boolean revenirAuDepart(TrajetDepot trajet) {

        if (trajet == null) {
            System.out.println("AUCUN TRAJET DE DEPOT ENREGISTRE");
            return false;
        }

        System.out.println("RETOUR PAR LE CHEMIN EXACTEMENT INVERSE");
        murDetecte = false;

        // Étape 1 : on avance de la distance reculée après le dépôt
        if (trajet.reculDepotCm > 0.5f) {
            float fait = avancerSecurise(
                    trajet.reculDepotCm, VITESSE_DEGAGEMENT);
            position.avancer(fait / 100.0f);
            if (murDetecte || fait < trajet.reculDepotCm - 2.0f) {
                System.out.println("RETOUR BLOQUE AVANT LA LIGNE BLANCHE");
                return false;
            }
        }

        // Étape 2 : on recule de la distance faite vers la ligne blanche
        if (trajet.distanceLigneCm > 0.5f) {
            float fait = mouvement.reculerCm(
                    trajet.distanceLigneCm, VITESSE_VERS_LIGNE);
            position.avancer(-fait / 100.0f);
            if (fait < trajet.distanceLigneCm - 2.0f) {
                System.out.println("RETOUR INCOMPLET DEPUIS LA LIGNE BLANCHE");
                return false;
            }
        }

        // Étape 3 : on recule de la distance faite vers le mur latéral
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

        // Retour terminé : on remet la position et le cap du départ
        position.restaurer(trajet.xDepart, trajet.yDepart, trajet.capDepart);
        murDetecte = false;
        dernierTrajetDepot = null;

        System.out.println("POINT DE RAMASSAGE RETROUVE");
        System.out.println("ORIENTATION INITIALE RETROUVEE : " + trajet.capDepart);
        System.out.println("NOUVEAU SCAN LOCAL POSSIBLE");
        return true;
    }

    // Méthode principale de la mission : scanne, ramasse et livre les palets
    // Renvoie le nombre de palets livrés
    public int ramasserTout() {

        long debut = System.currentTimeMillis();

        // On repart d'une position vide et sans zones interdites
        position = new Position();

        zonesInterdites.clear();

        int livres = 0;
        int echecsConsecutifs = 0;
        int nbScans = 0;

        boolean arret = false;

        // On continue tant qu'aucune limite n'est atteinte
        while (!arret
                && livres < NB_PALETS_MAX
                && nbScans < SCANS_MAX
                && !tempsEcoule(debut)) {

            nbScans++;

            System.out.println(
                    "SCAN " + nbScans);

            // On scanne devant le robot et on cherche les palets
            ArrayList<Mesure> mesures = scanner();

            sauvegarder(mesures);

            ArrayList<Mesure> candidats =
                    DetectPalets.trouverTous(mesures);

            // On transforme les mesures en cibles avec des coordonnées
            ArrayList<Cible> cibles =
                    construireCibles(candidats);

            System.out.println(
                    "CANDIDATS : " + cibles.size());

            // Aucune cible : il n'y a plus de palets, on arrête
            if (cibles.isEmpty()) {

                System.out.println("PLUS RIEN");

                break;
            }

            // On commence par la cible la plus proche
            Cible c = plusProche(cibles);

            while (c != null && !arret) {

                // Limite atteinte (palets ou temps) : on arrête tout
                if (livres >= NB_PALETS_MAX
                        || tempsEcoule(debut)) {

                    arret = true;

                    break;
                }

                // On note que cette cible a été essayée
                c.visite = true;

                if (visiterCible(c)) {

                    // Palet attrapé : on remet le compteur d'échecs à 0
                    echecsConsecutifs = 0;

                    System.out.println("PALET PRIS");

                    // Petit recul pour avoir la place de tourner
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

                        // S'il reste des palets, on revient au point de ramassage
                        if (livres < NB_PALETS_MAX) {

                            if (!revenirAuDepart(dernierTrajetDepot)) {
                                arret = true;
                            }
                        }

                        // On sort de la boucle pour refaire un scan
                        break;

                    } else {

                        System.out.println(
                                "MISSION ARRETEE : DEPOT NON CONFIRME");

                        arret = true;
                    }

                } else {

                    // Échec : on compte et on interdit cette zone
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

                    // Trop d'échecs d'affilée : on arrête la mission
                    if (echecsConsecutifs >= ECHECS_MAX) {

                        System.out.println(
                                "TROP D'ECHECS");

                        arret = true;
                    }
                }

                // On passe à la cible suivante
                c = plusProche(cibles);
            }
        }

        System.out.println(
                "FIN : " + livres + " PALET(S)");

        return livres;
    }

    // Arrête le robot et libère tout (moteurs et capteurs) à la fin du programme
    public void fermer() {

        mouvement.stoproue();

        attendreBras();

        mouvement.fermer();

        capteur.fermer();
    }
}
