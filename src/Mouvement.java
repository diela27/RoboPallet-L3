import lejos.hardware.motor.Motor;
import lejos.utility.Delay;

public class Mouvement {

    public Mouvement() { //Constructeur par défaut de la classe Mouvement.  
    }
    

   /**Fait avancer le robot tout droit pendant 3 secondes à une vitesse de 1000,
    puis arrête les roues.  */ 
    public void avancer() {
        
        // Définition de la vitesse des moteurs A et D à 1000 
        Motor.A.setSpeed(1000);
        Motor.D.setSpeed(1000);

        // Active les deux moteurs dans le sens "avancer" (marche avant)
        Motor.A.forward();
        Motor.D.forward();

        // Maintient l'action pendant 3000 millisecondes (3 secondes)
        Delay.msDelay(3000);
        stoproue();// Arrête les roues à la fin du délai
    }

    /**Fait reculer le robot pendant 3 secondes à une vitesse de 1000,
    puis arrête les roues.  */ 
    public void reculer() {
        Motor.A.setSpeed(1000);
        Motor.D.setSpeed(1000);

       // Active les deux moteurs dans le sens inverse (marche arrière)
        Motor.A.backward();
        Motor.D.backward();

        Delay.msDelay(3000);
        stoproue();
    }

    /*Fait pivoter le robot vers la droite pendant 760 millisecondes 
      à une vitesse de 200. */
    public void tournerDroite() {
        
    // Vitesse réduite à 200 pour plus de précision dans le virage
        Motor.A.setSpeed(200);
        Motor.D.setSpeed(200);

     // Le moteur A avance et le moteur D recule pour faire un tour sur place. 
        Motor.A.forward();
        Motor.D.backward();

    // Durée du virage (760 ms)
        Delay.msDelay(760);
        stoproue();
    }

   /* Fait pivoter le robot vers la gauche pendant 760 millisecondes 
      à une vitesse de 200.*/
    public void tournerGauche() {
        Motor.A.setSpeed(200);
        Motor.D.setSpeed(200);

     // Le moteur D avance et le moteur A recule pour pivoter sur place.
        Motor.A.backward();
        Motor.D.forward();

        Delay.msDelay(760);
        stoproue();
    }

    /** Ouvre le bras du robot (contrôlé par le moteur B) 
      pendant un temps i personnalisé.
      @param i la durée en millisecondes pendant laquelle le bras doit s'ouvrir.  */
     public void ourvirBras(int i) {
         
        // Vitesse du moteur du bras fixée à 500
        Motor.B.setSpeed(500);

        // Active le moteur pour ouvrir le bras
        Motor.B.forward();

        // Maintient l'ouverture pendant le temps 'i' fourni en paramètre
        Delay.msDelay(i);
        Motor.B.stop(); // Arrête le moteur du bras
    }

    /** Ferme le bras du robot (contrôlé par le moteur B) 
      pendant un temps personnalisé.
      @param i La durée en millisecondes pendant laquelle le bras doit se fermer.
     */
    public void fermerBras(int i) {
        Motor.B.setSpeed(500);
        Motor.B.backward(); // Active le moteur dans l'autre sens pour fermer le bras

        Delay.msDelay(i);// Maintient la fermeture pendant le temps 'i'
        Motor.B.stop();
    }

    /* Arrête immédiatement les deux moteurs principaux (A et D) 
      pour stopper les déplacements du robot.  */
    public void stoproue() {
        Motor.A.stop();
        Motor.D.stop();
    }

   /*Réinitialise les compteurs de tours (encodeurs) des moteurs A et D à zéro.
     C'est indispensable avant de commencer à mesurer une distance ou un angle précis.*/
      public void initialiserEncodeurs() {
        Motor.A.resetTachoCount();
        Motor.D.resetTachoCount();
    }

    /** Démarre une rotation du robot sur place pour effectuer un balayage (scan).
      Les moteurs tournent en sens inverse à une vitesse de 400.  */
     public void demarrerRotationScan() {
        Motor.A.setSpeed(400);
        Motor.D.setSpeed(400);

        Motor.A.backward();
        Motor.D.forward();
    }

    /* Calcule et retourne l'angle moyen de rotation parcouru par les moteurs 
      depuis leur réinitialisation, en utilisant les capteurs de position (encodeurs).
      @return L'angle moyen de rotation en degrés (en valeur absolue pour ignorer le sens).*/
    public float getRotationScan() {
        int angleA = Motor.A.getTachoCount();
        int angleD = Motor.D.getTachoCount();

        // Fait la moyenne des distances angulaires des deux moteurs (l'un tourne en négatif,
        // l'autre en positif, d'où l'utilisation de Math.abs pour additionner leurs amplitudes).
        return (Math.abs(angleA) + Math.abs(angleD)) / 2.0f;
    }

    /*Arrête la rotation du scan en coupant les moteurs principaux.*/
    public void arreterRotationScan() {
        stoproue();
    }
}
