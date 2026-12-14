
import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.hardware.sensor.EV3TouchSensor;
import lejos.hardware.sensor.EV3ColorSensor;
import lejos.robotics.SampleProvider;
import lejos.utility.Delay;

// Classe permettant de gérer les différents capteurs du robot
public class Capteur {

    // Identifiant correspondant à la couleur blanche
    private static final int ID_BLANC = 6;

    // Déclaration des trois capteurs utilisés par le robot
    private EV3UltrasonicSensor ultrason;
    private EV3TouchSensor tactile;
    private EV3ColorSensor couleur;

    // Déclaration des modes de lecture des différents capteurs
    private SampleProvider modeDistance;
    private SampleProvider modeTactile;
    private SampleProvider modeCouleur;

    // Tableaux permettant de stocker les valeurs mesurées
    private float[] mesureDistance;
    private float[] mesureTactile;
    private float[] mesureCouleur;

    // Constructeur : initialise et configure les capteurs du robot
    public Capteur() {

        // Initialisation du capteur ultrason sur le port S4
        ultrason = new EV3UltrasonicSensor(SensorPort.S4);

        // Initialisation du capteur tactile sur le port S2
        tactile = new EV3TouchSensor(SensorPort.S2);

        // Initialisation du capteur de couleur sur le port S1
        couleur = new EV3ColorSensor(SensorPort.S1);

        // Sélection du mode de mesure de distance
        modeDistance = ultrason.getDistanceMode();

        // Sélection du mode de détection du contact
        modeTactile = tactile.getTouchMode();

        // Sélection du mode de détection de l'identifiant de couleur
        modeCouleur = couleur.getColorIDMode();

        // Création des tableaux selon la taille des mesures de chaque capteur
        mesureDistance = new float[modeDistance.sampleSize()];
        mesureTactile = new float[modeTactile.sampleSize()];
        mesureCouleur = new float[modeCouleur.sampleSize()];
    }

    // Méthode permettant de récupérer la distance mesurée par le capteur ultrason
    public float getDistance() {

        // Récupération de la mesure dans le tableau
        modeDistance.fetchSample(mesureDistance, 0);

        // Retourner la distance mesurée en mètres
        return mesureDistance[0];
    }

    // Méthode permettant de vérifier si le capteur tactile est appuyé
    public boolean estTouche() {

        // Lecture de l'état du capteur tactile
        modeTactile.fetchSample(mesureTactile, 0);

        // Retourner true si le capteur détecte un contact
        return mesureTactile[0] > 0.5f;
    }

    // Méthode permettant de récupérer l'identifiant de la couleur détectée
    public int getCouleurID() {

        // Lecture de la valeur fournie par le capteur de couleur
        modeCouleur.fetchSample(mesureCouleur, 0);

        // Conversion de la valeur mesurée en entier
        return Math.round(mesureCouleur[0]);
    }

    // Méthode permettant de vérifier si le robot se trouve sur une ligne blanche
    public boolean estSurLigneBlanche() {

        // Effectuer trois mesures successives pour vérifier la couleur
        for (int i = 0; i < 3; i++) {

            // Si la couleur détectée n'est pas blanche, retourner false
            if (getCouleurID() != ID_BLANC) {
                return false;
            }

            // Attendre 10 millisecondes avant la mesure suivante
            Delay.msDelay(10);
        }

        // Les trois mesures étant blanches, retourner true
        return true;
    }

    // Méthode permettant de fermer tous les capteurs
    public void fermer() {

        // Libération des ressources du capteur ultrason
        ultrason.close();

        // Libération des ressources du capteur tactile
        tactile.close();

        // Libération des ressources du capteur de couleur
        couleur.close();
    }
}

    private float[] mesureTactile;
    private float[] mesureCouleur;

    public Capteur() {
        ultrason = new EV3UltrasonicSensor(SensorPort.S4);
        tactile = new EV3TouchSensor(SensorPort.S2);
        couleur = new EV3ColorSensor(SensorPort.S1);

        modeDistance = ultrason.getDistanceMode();
        modeTactile = tactile.getTouchMode();
        modeCouleur = couleur.getColorIDMode();

        mesureDistance = new float[modeDistance.sampleSize()];
        mesureTactile = new float[modeTactile.sampleSize()];
        mesureCouleur = new float[modeCouleur.sampleSize()];
    }

    
    public float getDistance() {
        modeDistance.fetchSample(mesureDistance, 0);
        return mesureDistance[0];
    }

    public boolean estTouche() {
        modeTactile.fetchSample(mesureTactile, 0);
        return mesureTactile[0] > 0.5f;
    }//o

    public int getCouleurID() {
        modeCouleur.fetchSample(mesureCouleur, 0);
        return Math.round(mesureCouleur[0]);
    }

    
    public boolean estSurLigneBlanche() {
        for (int i = 0; i < 3; i++) {
            if (getCouleurID() != ID_BLANC) {
                return false;
            }
            Delay.msDelay(10);
        }
        return true;
    }

    public void fermer() {
        ultrason.close();
        tactile.close();
        couleur.close();
    }
}
