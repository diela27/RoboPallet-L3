import lejos.utility.Delay;

public class Main {

    public static void main(String[] args) {
        Robot robot = new Robot();

        try {
            System.out.println("ROBOT PRET");
            System.out.println("DEMARRAGE AUTOMATIQUE DANS 3 SECONDES");
            Delay.msDelay(3000);

            int nombre = robot.ramasserTout();
            System.out.println("MISSION TERMINEE : " + nombre + " PALET(S)");

        } finally {
            robot.fermer();
            System.out.println("MOTEURS ET CAPTEURS FERMES");
        }
    }
}
//jy