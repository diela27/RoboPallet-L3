import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.hardware.sensor.EV3TouchSensor;
import lejos.hardware.sensor.EV3ColorSensor;
import lejos.robotics.SampleProvider;
import lejos.utility.Delay;

public class Capteur {

    private static final int ID_BLANC = 6;

    private EV3UltrasonicSensor ultrason;
    private EV3TouchSensor tactile;
    private EV3ColorSensor couleur;

    private SampleProvider modeDistance;
    private SampleProvider modeTactile;
    private SampleProvider modeCouleur;

    private float[] mesureDistance;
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
