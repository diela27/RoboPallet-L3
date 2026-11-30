
import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.robotics.SampleProvider;

public class Capteur {

    private EV3UltrasonicSensor capteur;
    private SampleProvider distance;
    private float[] mesure;

    public Capteur() {
        capteur = new EV3UltrasonicSensor(SensorPort.S2);
        distance = capteur.getDistanceMode();
        mesure = new float[distance.sampleSize()];
    }

    public float getDistance() {

        distance.fetchSample(mesure, 0);

        float d = mesure[0];

        if (Float.isNaN(d) || Float.isInfinite(d) || d <= 0) {
            return -1;
        }

        return d * 100;
    }

    public void fermer() {
        if (capteur != null) {
            capteur.close();
            capteur = null;
        }
    }
}
