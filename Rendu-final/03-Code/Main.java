
import lejos.utility.Delay;

// Classe principale permettant de lancer le programme autonome du robot
public class Main {

    public static void main(String[] args) {

        // Création d'une instance de la classe Robot
        Robot robot = new Robot();

        try {

            // Afficher un message indiquant que le robot est prêt
            System.out.println("ROBOT PRET");

            // Informer l'utilisateur que le démarrage automatique aura lieu dans 3 secondes
            System.out.println("DEMARRAGE AUTOMATIQUE DANS 3 SECONDES");

            // Mettre le programme en pause pendant 3 secondes avant le démarrage
            Delay.msDelay(3000);

            // Lancer la mission de récupération automatique des palettes
            // La méthode ramasserTout() retourne le nombre de palettes ramassées
            int nombre = robot.ramasserTout();

            // Afficher le nombre total de palettes récupérées à la fin de la mission
            System.out.println("MISSION TERMINEE : " + nombre + " PALET(S)");

        } finally {

            // Fermer tous les moteurs et les capteurs du robot
            // Cette instruction est exécutée même si une erreur survient pendant la mission
            robot.fermer();

            // Afficher un message confirmant la fermeture des composants
            System.out.println("MOTEURS ET CAPTEURS FERMES");
        }
    }
}
//jy
