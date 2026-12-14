
import lejos.hardware.motor.EV3LargeRegulatedMotor;
import lejos.hardware.port.MotorPort;
import lejos.utility.Delay;

// Classe permettant de gérer les déplacements du robot et les mouvements de son bras
public class Mouvement {

    // Vitesse de rotation utilisée par défaut pour les changements de direction
    private static final int VITESSE_ROTATION_DEFAUT = 400;

    // Vitesse minimale autorisée pour les moteurs des roues
    private static final int VITESSE_MIN_ROUES = 200;

    // Angle correspondant à la position ouverte du bras
    private static final int POSITION_OUVERT = 350;

    // Angle correspondant à la position de prise de la palette
    private static final int POSITION_PRISE = 60;

    // Vitesse utilisée pour ouvrir le bras
    private static final int VITESSE_OUVERTURE = 500;

    // Vitesse utilisée pour fermer le bras
    private static final int VITESSE_FERMETURE = 500;

    // Coefficient permettant de convertir les degrés des moteurs en centimètres
    private static final float DEGRES_PAR_CM = 21.9f;

    // Déclaration des moteurs des deux roues et du bras
    private EV3LargeRegulatedMotor moteurGauche;
    private EV3LargeRegulatedMotor moteurDroit;
    private EV3LargeRegulatedMotor moteurBras;

    // Constructeur : initialise les moteurs du robot
    public Mouvement() {

        // Initialisation du moteur de la roue gauche sur le port A
        moteurGauche = new EV3LargeRegulatedMotor(MotorPort.A);

        // Initialisation du moteur de la roue droite sur le port C
        moteurDroit = new EV3LargeRegulatedMotor(MotorPort.C);

        // Initialisation du moteur du bras sur le port D
        moteurBras = new EV3LargeRegulatedMotor(MotorPort.D);

        // Remise à zéro du compteur de rotation du moteur du bras
        moteurBras.resetTachoCount();
    }

    // Méthode permettant de garantir une vitesse minimale aux roues
    private int vitesseRoues(int vitesse) {

        // Retourner la vitesse demandée si elle est suffisante,
        // sinon utiliser la vitesse minimale autorisée
        return Math.max(VITESSE_MIN_ROUES, vitesse);
    }

    // Méthode permettant d'ouvrir le bras du robot
    public void ouvrirBras(int dureeMaxMs) {

        // Commander le bras vers sa position ouverte
        // avec une vitesse définie et une durée maximale
        allerBras(POSITION_OUVERT, VITESSE_OUVERTURE, dureeMaxMs);
    }

    // Méthode permettant de fermer le bras pour saisir une palette
    public void fermerBras(int dureeMaxMs) {

        // Commander le bras vers sa position de prise
        // avec une vitesse définie et une durée maximale
        allerBras(POSITION_PRISE, VITESSE_FERMETURE, dureeMaxMs);
    }

    // Méthode interne permettant de déplacer le bras vers un angle précis
    private void allerBras(int angle, int vitesse, long dureeMaxMs) {

        // Définir la vitesse de rotation du moteur du bras
        moteurBras.setSpeed(vitesse);

        // Commander le moteur pour atteindre l'angle demandé
        // Le paramètre true permet de lancer le mouvement sans attendre sa fin
        moteurBras.rotateTo(angle, true);

        // Enregistrer l'heure de début du déplacement
        long debut = System.currentTimeMillis();

        // Attendre tant que le moteur est en mouvement
        // et que la durée maximale autorisée n'est pas dépassée
        while (moteurBras.isMoving()
                && System.currentTimeMillis() - debut < dureeMaxMs) {

            // Attendre 10 millisecondes avant de vérifier à nouveau
            Delay.msDelay(10);
        }

        // Arrêter le moteur du bras à la fin du déplacement ou du délai
        moteurBras.stop();
    }

    // Méthode permettant d'arrêter les deux moteurs des roues
    public void stoproue() {

        // Arrêter le moteur gauche sans attendre immédiatement sa fin
        moteurGauche.stop(true);

        // Arrêter le moteur droit sans attendre immédiatement sa fin
        moteurDroit.stop(true);

        // Attendre que le moteur gauche ait terminé son arrêt
        moteurGauche.waitComplete();

        // Attendre que le moteur droit ait terminé son arrêt
        moteurDroit.waitComplete();
    }

    // Méthode permettant de faire avancer le robot continuellement
    public void avancerContinu(int vitesse) {

        // Vérifier et ajuster la vitesse des roues
        int v = vitesseRoues(vitesse);

        // Définir la vitesse du moteur gauche
        moteurGauche.setSpeed(v);

        // Définir la vitesse du moteur droit
        moteurDroit.setSpeed(v);

        // Faire tourner la roue gauche vers l'avant
        moteurGauche.forward();

        // Faire tourner la roue droite vers l'avant
        moteurDroit.forward();
    }

    // Méthode permettant de faire reculer le robot continuellement
    public void reculerContinu(int vitesse) {

        // Vérifier et ajuster la vitesse des roues
        int v = vitesseRoues(vitesse);

        // Définir la vitesse du moteur gauche
        moteurGauche.setSpeed(v);

        // Définir la vitesse du moteur droit
        moteurDroit.setSpeed(v);

        // Faire tourner la roue gauche vers l'arrière
        moteurGauche.backward();

        // Faire tourner la roue droite vers l'arrière
        moteurDroit.backward();
    }

    // Méthode permettant de remettre à zéro les compteurs des moteurs des roues
    public void initialiserEncodeurs() {

        // Réinitialiser le compteur de rotation du moteur gauche
        moteurGauche.resetTachoCount();

        // Réinitialiser le compteur de rotation du moteur droit
        moteurDroit.resetTachoCount();
    }

    // Méthode permettant de calculer la distance parcourue en centimètres
    public float getAvanceCm() {

        // Récupérer le nombre de degrés parcourus par le moteur gauche
        int a = moteurGauche.getTachoCount();

        // Récupérer le nombre de degrés parcourus par le moteur droit
        int c = moteurDroit.getTachoCount();

        // Calculer la moyenne des rotations des deux roues
        // puis convertir cette valeur en centimètres
        return ((a + c) / 2.0f) / DEGRES_PAR_CM;
    }

    // Méthode permettant de faire avancer le robot sur une distance précise
    public float avancerCm(float cm, int vitesse) {

        // Ajuster la vitesse des moteurs
        int v = vitesseRoues(vitesse);

        // Remettre les compteurs des moteurs à zéro avant le déplacement
        initialiserEncodeurs();

        // Calculer la durée maximale autorisée pour effectuer le déplacement
        long limite = (long) (cm * DEGRES_PAR_CM / v
                * 1000.0f * 1.5f) + 2000;

        // Enregistrer l'heure de début du déplacement
        long debut = System.currentTimeMillis();

        // Démarrer l'avancement du robot
        avancerContinu(v);

        // Continuer à avancer jusqu'à atteindre la distance demandée
        // ou jusqu'à dépasser la durée maximale autorisée
        while (getAvanceCm() < cm
                && System.currentTimeMillis() - debut < limite) {

            // Attendre 5 millisecondes avant de vérifier la distance
            Delay.msDelay(5);
        }

        // Arrêter les deux roues à la fin du déplacement
        stoproue();

        // Retourner la distance réellement parcourue
        return getAvanceCm();
    }

    // Méthode permettant de faire reculer le robot sur une distance précise
    public float reculerCm(float cm, int vitesse) {

        // Ajuster la vitesse des moteurs
        int v = vitesseRoues(vitesse);

        // Réinitialiser les compteurs des moteurs avant le recul
        initialiserEncodeurs();

        // Calculer la durée maximale autorisée pour le déplacement
        long limite = (long) (cm * DEGRES_PAR_CM / v
                * 1000.0f * 1.5f) + 2000;

        // Enregistrer l'heure de début du déplacement
        long debut = System.currentTimeMillis();

        // Démarrer le recul du robot
        reculerContinu(v);

        // Continuer à reculer jusqu'à atteindre la distance demandée
        // ou jusqu'à dépasser la durée maximale autorisée
        while (-getAvanceCm() < cm
                && System.currentTimeMillis() - debut < limite) {

            // Attendre 5 millisecondes avant de vérifier la distance
            Delay.msDelay(5);
        }

        // Arrêter les deux moteurs des roues
        stoproue();

        // Retourner la distance réellement parcourue en valeur positive
        return -getAvanceCm();
    }

    // Méthode permettant de démarrer une rotation du robot vers la gauche
    // Utilisée notamment pendant le balayage de détection
    public void demarrerRotationScan() {

        // Définir la vitesse du moteur gauche
        moteurGauche.setSpeed(VITESSE_MIN_ROUES);

        // Définir la vitesse du moteur droit
        moteurDroit.setSpeed(VITESSE_MIN_ROUES);

        // Faire tourner la roue gauche vers l'arrière
        moteurGauche.backward();

        // Faire tourner la roue droite vers l'avant
        moteurDroit.forward();
    }

    // Méthode permettant de démarrer une rotation du robot vers la droite
    public void demarrerRotationScanDroite() {

        // Définir la vitesse du moteur gauche
        moteurGauche.setSpeed(VITESSE_MIN_ROUES);

        // Définir la vitesse du moteur droit
        moteurDroit.setSpeed(VITESSE_MIN_ROUES);

        // Faire tourner la roue gauche vers l'avant
        moteurGauche.forward();

        // Faire tourner la roue droite vers l'arrière
        moteurDroit.backward();
    }

    // Méthode permettant de récupérer la rotation effectuée pendant le balayage
    public float getRotationScan() {

        // Récupérer la rotation du moteur gauche
        int a = moteurGauche.getTachoCount();

        // Récupérer la rotation du moteur droit
        int c = moteurDroit.getTachoCount();

        // Calculer la moyenne des valeurs absolues des rotations
        return (Math.abs(a) + Math.abs(c)) / 2.0f;
    }

    // Méthode permettant d'arrêter la rotation du robot pendant le balayage
    public void arreterRotationScan() {

        // Arrêter les deux moteurs des roues
        stoproue();
    }

    // Méthode permettant de tourner le robot vers la gauche
    // en utilisant la vitesse de rotation par défaut
    public void tournerGaucheDegres(float degres, float tourComplet) {

        // Appeler la méthode de rotation avec la vitesse par défaut
        tournerGaucheDegres(degres, tourComplet, VITESSE_ROTATION_DEFAUT);
    }

    // Méthode permettant de tourner le robot vers la gauche
    // avec un angle et une vitesse personnalisés
    public void tournerGaucheDegres(float degres, float tourComplet, int vitesse) {

        // Garantir que la vitesse ne soit pas inférieure à la vitesse minimale
        int v = Math.max(VITESSE_MIN_ROUES, vitesse);

        // Réinitialiser les compteurs des moteurs avant la rotation
        initialiserEncodeurs();

        // Calculer la rotation nécessaire pour atteindre l'angle demandé
        float cible = degres * tourComplet / 360.0f;

        // Définir la vitesse du moteur gauche
        moteurGauche.setSpeed(v);

        // Définir la vitesse du moteur droit
        moteurDroit.setSpeed(v);

        // Faire tourner la roue gauche vers l'arrière
        moteurGauche.backward();

        // Faire tourner la roue droite vers l'avant
        moteurDroit.forward();

        // Continuer la rotation jusqu'à atteindre la valeur cible
        while (getRotationScan() < cible) {

            // Attendre 2 millisecondes avant de vérifier la rotation
            Delay.msDelay(2);
        }

        // Arrêter le robot une fois l'angle atteint
        stoproue();
    }

    // Méthode permettant de tourner le robot vers la droite
    // en utilisant la vitesse de rotation par défaut
    public void tournerDroiteDegres(float degres, float tourComplet) {

        // Appeler la méthode de rotation avec la vitesse par défaut
        tournerDroiteDegres(degres, tourComplet, VITESSE_ROTATION_DEFAUT);
    }

    // Méthode permettant de tourner le robot vers la droite
    // avec un angle et une vitesse personnalisés
    public void tournerDroiteDegres(float degres, float tourComplet, int vitesse) {

        // Garantir que la vitesse ne soit pas inférieure à la vitesse minimale
        int v = Math.max(VITESSE_MIN_ROUES, vitesse);

        // Réinitialiser les compteurs des moteurs avant la rotation
        initialiserEncodeurs();

        // Calculer la rotation nécessaire pour atteindre l'angle demandé
        float cible = degres * tourComplet / 360.0f;

        // Définir la vitesse du moteur gauche
        moteurGauche.setSpeed(v);

        // Définir la vitesse du moteur droit
        moteurDroit.setSpeed(v);

        // Faire tourner la roue gauche vers l'avant
        moteurGauche.forward();

        // Faire tourner la roue droite vers l'arrière
        moteurDroit.backward();

        // Continuer la rotation jusqu'à atteindre la valeur cible
        while (getRotationScan() < cible) {

            // Attendre 2 millisecondes avant de vérifier la rotation
            Delay.msDelay(2);
        }

        // Arrêter le robot une fois l'angle atteint
        stoproue();
    }

    // Méthode permettant de fermer proprement les moteurs du robot
    public void fermer() {

        // Arrêter les deux roues avant de fermer les moteurs
        stoproue();

        // Libérer les ressources du moteur gauche
        moteurGauche.close();

        // Libérer les ressources du moteur droit
        moteurDroit.close();

        // Libérer les ressources du moteur du bras
        moteurBras.close();
    }
}

    public Mouvement() {
        moteurGauche = new EV3LargeRegulatedMotor(MotorPort.A);
        moteurDroit = new EV3LargeRegulatedMotor(MotorPort.C);
        moteurBras = new EV3LargeRegulatedMotor(MotorPort.D);
        moteurBras.resetTachoCount();
    }

    private int vitesseRoues(int vitesse) {
        return Math.max(VITESSE_MIN_ROUES, vitesse);
    }

    public void ouvrirBras(int dureeMaxMs) {
        allerBras(POSITION_OUVERT, VITESSE_OUVERTURE, dureeMaxMs);
    }

    public void fermerBras(int dureeMaxMs) {
        allerBras(POSITION_PRISE, VITESSE_FERMETURE, dureeMaxMs);
    }

    private void allerBras(int angle, int vitesse, long dureeMaxMs) {
        moteurBras.setSpeed(vitesse);
        moteurBras.rotateTo(angle, true);
        long debut = System.currentTimeMillis();
        while (moteurBras.isMoving()
                && System.currentTimeMillis() - debut < dureeMaxMs) {
            Delay.msDelay(10);
        }
        moteurBras.stop();
    }

    public void stoproue() {
        moteurGauche.stop(true);
        moteurDroit.stop(true);
        moteurGauche.waitComplete();
        moteurDroit.waitComplete();
    }

    public void avancerContinu(int vitesse) {
        int v = vitesseRoues(vitesse);
        moteurGauche.setSpeed(v);
        moteurDroit.setSpeed(v);
        moteurGauche.forward();
        moteurDroit.forward();
    }

    public void reculerContinu(int vitesse) {
        int v = vitesseRoues(vitesse);
        moteurGauche.setSpeed(v);
        moteurDroit.setSpeed(v);
        moteurGauche.backward();
        moteurDroit.backward();
    }

    public void initialiserEncodeurs() {
        moteurGauche.resetTachoCount();
        moteurDroit.resetTachoCount();
    }

    public float getAvanceCm() {
        int a = moteurGauche.getTachoCount();
        int c = moteurDroit.getTachoCount();
        return ((a + c) / 2.0f) / DEGRES_PAR_CM;
    }

    public float avancerCm(float cm, int vitesse) {
        int v = vitesseRoues(vitesse);
        initialiserEncodeurs();
        long limite = (long) (cm * DEGRES_PAR_CM / v
                * 1000.0f * 1.5f) + 2000;
        long debut = System.currentTimeMillis();
        avancerContinu(v);
        while (getAvanceCm() < cm
                && System.currentTimeMillis() - debut < limite) {
            Delay.msDelay(5);
        }
        stoproue();
        return getAvanceCm();
    }

    public float reculerCm(float cm, int vitesse) {
        int v = vitesseRoues(vitesse);
        initialiserEncodeurs();
        long limite = (long) (cm * DEGRES_PAR_CM / v
                * 1000.0f * 1.5f) + 2000;
        long debut = System.currentTimeMillis();
        reculerContinu(v);
        while (-getAvanceCm() < cm
                && System.currentTimeMillis() - debut < limite) {
            Delay.msDelay(5);
        }
        stoproue();
        return -getAvanceCm();
    }

    
    public void demarrerRotationScan() {
        moteurGauche.setSpeed(VITESSE_MIN_ROUES);
        moteurDroit.setSpeed(VITESSE_MIN_ROUES);
        moteurGauche.backward();
        moteurDroit.forward();
    }

    public void demarrerRotationScanDroite() {
        moteurGauche.setSpeed(VITESSE_MIN_ROUES);
        moteurDroit.setSpeed(VITESSE_MIN_ROUES);
        moteurGauche.forward();
        moteurDroit.backward();
    }

    public float getRotationScan() {
        int a = moteurGauche.getTachoCount();
        int c = moteurDroit.getTachoCount();
        return (Math.abs(a) + Math.abs(c)) / 2.0f;
    }

    public void arreterRotationScan() {
        stoproue();
    }
//ll
    public void tournerGaucheDegres(float degres, float tourComplet) {
        tournerGaucheDegres(degres, tourComplet, VITESSE_ROTATION_DEFAUT);
    }

    public void tournerGaucheDegres(float degres, float tourComplet, int vitesse) {
        int v = Math.max(VITESSE_MIN_ROUES, vitesse);
        initialiserEncodeurs();
        float cible = degres * tourComplet / 360.0f;
        moteurGauche.setSpeed(v);
        moteurDroit.setSpeed(v);
        moteurGauche.backward();
        moteurDroit.forward();
        while (getRotationScan() < cible) {
            Delay.msDelay(2);
        }
        stoproue();
    }

    public void tournerDroiteDegres(float degres, float tourComplet) {
        tournerDroiteDegres(degres, tourComplet, VITESSE_ROTATION_DEFAUT);
    }

    public void tournerDroiteDegres(float degres, float tourComplet, int vitesse) {
        int v = Math.max(VITESSE_MIN_ROUES, vitesse);
        initialiserEncodeurs();
        float cible = degres * tourComplet / 360.0f;
        moteurGauche.setSpeed(v);
        moteurDroit.setSpeed(v);
        moteurGauche.forward();
        moteurDroit.backward();
        while (getRotationScan() < cible) {
            Delay.msDelay(2);
        }
        stoproue();
    }

    public void fermer() {
        stoproue();
        moteurGauche.close();
        moteurDroit.close();
        moteurBras.close();
    }
}
