/**
 * Classe Mesure représente un point de relevé effectué lors d'un balayage / scan du robot,
 * associant un angle de rotation à une distance mesurée par le capteur.
 */


public class Mesure {

    // Angle (en degrés) auquel la mesure a été effectuée lors de la rotation
    private float angle;

    // Distance mesurée à cet angle (en mètres ou centimètres selon l'unité utilisée)
    private float distance;
    
/**
     * Constructeur : crée une nouvelle mesure associant un angle et une distance.
     *
     * le param angle : relève l'angle lors de la mesure
     *le param distance : distance relevée à cet angle
     */
    public Mesure(float angle, float distance) {
        this.angle = angle;
        this.distance = distance;
    }
    
// Retourne l'angle enregistré pour cette mesure
    
    public float getAngle() {
        return angle;
    }
// Retourne la distance enregistrée pour cette mesure
    public float getDistance() {
        return distance;
    }
}
