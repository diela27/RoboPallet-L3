// Classe qui représente une mesure du capteur ultrason :
// un angle (où le robot regarde) et la distance mesurée dans cette direction
public class Mesure {

    // Angle du robot au moment de la mesure
    private float angle;

    // Distance mesurée dans cette direction (en mètres)
    private float distance;

    // Constructeur : crée une mesure avec un angle et une distance
    public Mesure(float angle, float distance) {

        // this.angle est l'attribut de la classe, angle est la valeur reçue en paramètre
        this.angle = angle;
        this.distance = distance;
    }

    // Renvoie l'angle de la mesure
    public float getAngle() {
        return angle;
    }

    // Renvoie la distance de la mesure
    public float getDistance() {
        return distance;
    }
}
