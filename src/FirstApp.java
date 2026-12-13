
import lejos.hardware.Button;
import lejos.hardware.lcd.LCD;
import lejos.utility.Delay;

public class FirstApp {

    public static void main(String[] args) {

        Capteur capteur = new Capteur();

        try {
            LCD.clear();

            LCD.drawString("TEST CAPTEUR", 0, 0);
            LCD.drawString("Ultrason S2", 0, 1);
            LCD.drawString("Distance :", 0, 3);

            while (!Button.ESCAPE.isDown()) {

                float distance = capteur.getDistance();

                // Effacer l'ancienne mesure
                LCD.drawString("                ", 0, 4);

                if (Float.isInfinite(distance)) {

                    LCD.drawString("Aucun echo", 0, 4);

                } else if (Float.isNaN(distance) || distance <= 0) {

                    LCD.drawString("Mesure invalide", 0, 4);

                } else {
//kt
                    int cm = Math.round(distance * 100);

                    LCD.drawString(cm + " cm", 0, 4);
                }

                Delay.msDelay(100);
            }

        } finally {
            capteur.fermer();
            LCD.clear();
        }
    }
}
