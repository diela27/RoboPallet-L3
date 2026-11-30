// Imports : classes de la bibliothèque leJOS nécessaires pour utiliser le capteur
import lejos.hardware.port.SensorPort;              // représente les ports d'entrée de la brique (S1, S2, S3, S4)
import lejos.hardware.sensor.EV3UltrasonicSensor;   // capteur à ultrasons LEGO EV3
import lejos.robotics.SampleProvider;               // interface qui fournit des mesures (échantillons)

/**
 * Classe Capteur (couche matérielle).
 * Encapsule l'accès au capteur à ultrasons branché sur le port S2.
 * Les autres classes (Robot, etc.) n'ont pas besoin de connaître
 * les détails de leJOS : elles appellent simplement getDistance().
 */
public class Capteur {

    // Le capteur à ultrasons physique (branché sur le port S2)
    private EV3UltrasonicSensor capteur;

    // Fournisseur de mesures de distance, obtenu à partir du capteur
    private SampleProvider distance;

    // Tableau qui reçoit la mesure : leJOS écrit le résultat dans ce tableau
    private float[] mesure;

    /**
     * Constructeur : initialise le capteur et le met en mode "distance".
     */
    public Capteur() {
        // Création du capteur sur le port S2
        capteur = new EV3UltrasonicSensor(SensorPort.S2);

        // Sélection du mode distance (le capteur mesure alors la distance à un obstacle)
        distance = capteur.getDistanceMode();

        // Création d'un tableau de la taille d'un échantillon (ici 1 case)
        mesure = new float[distance.sampleSize()];
    }

    /**
     * Lit la distance courante mesurée par le capteur.
     *
     * @return la distance mesurée. Attention : leJOS renvoie des MÈTRES
     *         (par exemple 0.45 pour 45 cm). Si le capteur ne voit rien
     *         (hors de portée), la valeur peut être Infinity.
     */
    public float getDistance() {
        // Demande une mesure au capteur et la range dans la case 0 du tableau
        distance.fetchSample(mesure, 0);

        // Renvoie la valeur mesurée
        return mesure[0];
    }

    /**
     * Libère le capteur. À appeler à la fin du programme
     * pour libérer proprement le port S2.
     */
    public void fermer() {
        capteur.close();
    }
}
