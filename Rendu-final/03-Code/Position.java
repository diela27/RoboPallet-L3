public class Position {

    private float x;     
    private float y;     
    private float cap;  

    public Position() {
        x = 0;
        y = 0;
        cap = 0;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getCap() {
        return cap;
    }

    public void tourner(float degres) {

        cap += degres;
//hh
        while (cap > 180.0f) {
            cap -= 360.0f;
        }

        while (cap <= -180.0f) {
            cap += 360.0f;
        }
    }

    public void avancer(float metres) {

        double c = Math.toRadians(cap);

        x += metres * (float) Math.cos(c);
        y += metres * (float) Math.sin(c);
    }

    
    public float angleVers(float px, float py) {

        double cible = Math.toDegrees(Math.atan2(py - y, px - x));

        float rel = (float) (cible - cap);

        while (rel > 180.0f) {
            rel -= 360.0f;
        }

        while (rel <= -180.0f) {
            rel += 360.0f;
        }

        return rel;
    }

    public float distanceVers(float px, float py) {

        float dx = px - x;
        float dy = py - y;

        return (float) Math.sqrt(dx * dx + dy * dy);
    }

  
    public void restaurer(float x, float y, float cap) {
        this.x = x;
        this.y = y;

        while (cap > 180.0f) {
            cap -= 360.0f;
        }
        while (cap <= -180.0f) {
            cap += 360.0f;
        }

        this.cap = cap;
    }


    public void reinitialiser() {
        x = 0.0f;
        y = 0.0f;
        cap = 0.0f;
    }

   
    public void recaler(float px, float py, float distance) {

        double c = Math.toRadians(cap);

        x = px - distance * (float) Math.cos(c);
        y = py - distance * (float) Math.sin(c);
    }
}



































