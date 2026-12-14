import lejos.hardware.Button;
import lejos.hardware.motor.EV3LargeRegulatedMotor;
import lejos.hardware.port.MotorPort;
// Classe permettant de calibrer le bras du robot
public class CalibrerBras {

    public static void main(String[] args) {
   // Initialisation du moteur du bras sur le port D
        EV3LargeRegulatedMotor bras = new EV3LargeRegulatedMotor(MotorPort.D);

        try {
 // Première étape : placer le bras en position fermée
// flt() relâche le moteur pour pouvoir bouger le bras à la main     
            bras.flt();

            System.out.println("1) Bras FERME");
            System.out.println("puis ENTER");
// On attend que l'utilisateur ait fermé le bras et appuie sur ENTER
            Button.ENTER.waitForPressAndRelease();
            
// On remet le compteur d'angle à 0 : la position fermée sert de référence
            bras.resetTachoCount();//ip

            System.out.println("2) Bras OUVERT");
            System.out.println("comme voulu, ENTER");
            // Attendre que l'utilisateur appuie sur ENTER
            Button.ENTER.waitForPressAndRelease();
// Enregistrer l'angle correspondant à la position ouverte
            int ouvert = bras.getTachoCount();

            System.out.println("3) Bras SUR LE");
            System.out.println("PALET, ENTER");
        
 // On attend que le bras soit placé sur le palet, puis ENTER
            Button.ENTER.waitForPressAndRelease();
            
// Enregistrer l'angle correspondant à la position où le bras tient le palet
            int prise = bras.getTachoCount();
  // Deuxième étape : placer le bras dans sa position ouverte
            System.out.println("OUVERT : " + ouvert);
            System.out.println("PRISE : " + prise);
            System.out.println("ESCAPE pour finir");
            
// On garde l'affichage jusqu'à ce que l'utilisateur appuie sur ESCAPE
            Button.ESCAPE.waitForPressAndRelease();

        } finally {
            
// Libérer le moteur à la fin du programme, même s'il y a eu une erreur
            bras.close();
        }
    }
}
