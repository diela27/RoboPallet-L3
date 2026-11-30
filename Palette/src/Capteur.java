
	import lejos.hardware.port.SensorPort;
	import lejos.hardware.sensor.EV3UltrasonicSensor;
	import lejos.robotics.SampleProvider;

import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.robotics.SampleProvider;

import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.robotics.SampleProvider;

public class Capteur {

    private EV3UltrasonicSensor capteur;
    private SampleProvider distance;
    private float[] mesure;

    // Initialisation du capteur ultrasonique sur S2
    public Capteur() {
        capteur = new EV3UltrasonicSensor(SensorPort.S2);

        distance = capteur.getDistanceMode();
        mesure = new float[distance.sampleSize()];
    }

    // Lire la distance en mètres
    public float getDistance() {

        distance.fetchSample(mesure, 0);

        float valeur = mesure[0];

        if (Float.isNaN(valeur) ||
            Float.isInfinite(valeur) ||
            valeur <= 0) {
            return -1;
        }

        return valeur;
    }

    // Fermer le capteur
    public void fermer() {
        if (capteur != null) {
            capteur.close();
            capteur = null;
        }
    }
}
