import lejos.hardware.motor.EV3LargeRegulatedMotor;
import lejos.hardware.port.MotorPort;
import lejos.utility.Delay;

public class Mouvement {

    private static final int VITESSE_ROTATION_DEFAUT = 400;
    private static final int VITESSE_MIN_ROUES = 200;

    private static final int POSITION_OUVERT = 350;
    private static final int POSITION_PRISE = 60;

    private static final int VITESSE_OUVERTURE = 500;
    private static final int VITESSE_FERMETURE = 500;

    private static final float DEGRES_PAR_CM = 21.9f;

    private EV3LargeRegulatedMotor moteurGauche;
    private EV3LargeRegulatedMotor moteurDroit;
    private EV3LargeRegulatedMotor moteurBras;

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
