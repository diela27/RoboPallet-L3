
package MonProject;

import java.util.Arrays;
import lejos.hardware.port.Port;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.hardware.ev3.LocalEV3;
import lejos.robotics.SampleProvider;

//-----------------------------------------------BASE DE LA CLASSE-------------------------------------------------

public class DistanceCapteur {
	private EV3UltrasonicSensor capteurDistance;
	private SampleProvider distanceSampler;
	private float[] sample;
	
	public DistanceCapteur () {
		capteurDistance = new EV3UltrasonicSensor(LocalEV3.get().getPort("S4"));   // Initialisation du capteur
		distanceSampler = capteurDistance.getDistanceMode(); // Mode pour obtenir l'état du capteur
		sample = new float[distanceSampler.sampleSize()]; // Stocke le résultat du capteur
	}
	
	public DistanceCapteur (Port port) {
		capteurDistance = new EV3UltrasonicSensor(port);   // Initialisation du capteur
		distanceSampler = capteurDistance.getDistanceMode(); // Mode pour obtenir l'état du capteur
		sample = new float[distanceSampler.sampleSize()]; // Stocke le résultat du capteur
	}

//-----------------------------------------------Méthodes-------------------------------------------------
	

	public float[][] recherche(float[][] tab, float angle) {
	    tab = Arrays.copyOf(tab, tab.length + 1);

	    tab[tab.length - 1] = new float[2];
	    tab[tab.length - 1][0] = angle;
	    tab[tab.length - 1][1] = getDistance();

	    return tab;
	}
	
	}

	public float getDistance() {//renvoie la distance actuellement captée par le robot
        setSample();  // Remplir le tableau sample avec les données du capteur
        return sample[0];  // Retourner la première valeur, qui est la distance mesurée en mètres
	}
	
	public void fermer() {//ferme le capteur de distance
        capteurDistance.close();
	}
	
	public void ouvrir() {//ouvre le capteur de distance
        capteurDistance.enable();
	}
	
//-----------------------------------------------Getters and setters-------------------------------------------------
	
 	public void setSample () {
		distanceSampler.fetchSample(sample,0);
	}

	public float[] getSample () {
		return sample;
	}

	public EV3UltrasonicSensor getCapteurDistance() {
		return capteurDistance;
	}
	
	public SampleProvider getDistanceSampler() {
		return distanceSampler;
	}
	

	public class TestDistanceCapteur {

	    public static void main(String[] args) {

	        DistanceCapteur capteur = new DistanceCapteur();
	        EV3LargeRegulatedMotor palette = Motor.A;

	        float[][] tab = new float[0][2];

	        try {
	            capteur.ouvrir();

	            palette.resetTachoCount();
	            palette.setSpeed(30);

	            // Scanner de 0 à 360 degrés
	            for (int angle = 0; angle < 360; angle += 5) {

	                // Tourner jusqu'à l'angle demandé
	                palette.rotateTo(angle, false);

	                // Attendre brièvement la stabilisation du capteur
	                Thread.sleep(100);

	                // Enregistrer l'angle et la distance
	                float angleReel = palette.getTachoCount();
	                tab = capteur.recherche(tab, angleReel);
	            }

	            // Afficher toutes les mesures
	            System.out.println("Résultats du scan :");

	            for (int i = 0; i < tab.length; i++) {
	                System.out.println(
	                    "Angle : " + tab[i][0]
	                    + "° ; Distance : " + tab[i][1] + " m"
	                );
	            }

	        } catch (InterruptedException e) {
	            Thread.currentThread().interrupt();

	        } finally {
	            palette.stop();
	            capteur.fermer();
	            palette.close();
	        }
	    }
	}

}