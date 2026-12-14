import lejos.hardware.Button;
import lejos.hardware.motor.EV3LargeRegulatedMotor;
import lejos.hardware.port.MotorPort;

public class CalibrerBras {

    public static void main(String[] args) {

        EV3LargeRegulatedMotor bras = new EV3LargeRegulatedMotor(MotorPort.D);

        try {

            
            bras.flt();

            System.out.println("1) Bras FERME");
            System.out.println("puis ENTER");
            Button.ENTER.waitForPressAndRelease();

            bras.resetTachoCount();//ip

            System.out.println("2) Bras OUVERT");
            System.out.println("comme voulu, ENTER");
            Button.ENTER.waitForPressAndRelease();

            int ouvert = bras.getTachoCount();

            System.out.println("3) Bras SUR LE");
            System.out.println("PALET, ENTER");
            Button.ENTER.waitForPressAndRelease();

            int prise = bras.getTachoCount();

            System.out.println("OUVERT : " + ouvert);
            System.out.println("PRISE : " + prise);
            System.out.println("ESCAPE pour finir");

            Button.ESCAPE.waitForPressAndRelease();

        } finally {

            bras.close();
        }
    }
}