
 // Classe permettant de gérer la position et l'orientation du robot
public class Position {

    // Coordonnée horizontale du robot dans le repère
    private float x;

    // Coordonnée verticale du robot dans le repère
    private float y;

    // Direction actuelle du robot exprimée en degrés
    private float cap;

    // Constructeur : initialise la position et l'orientation du robot
    public Position() {

        // Initialiser la coordonnée horizontale à zéro
        x = 0;

        // Initialiser la coordonnée verticale à zéro
        y = 0;

        // Initialiser l'orientation du robot à zéro degré
        cap = 0;
    }

    // Méthode permettant de récupérer la coordonnée horizontale
    public float getX() {
        return x;
    }

    // Méthode permettant de récupérer la coordonnée verticale
    public float getY() {
        return y;
    }

    // Méthode permettant de récupérer l'orientation actuelle du robot
    public float getCap() {
        return cap;
    }

    // Méthode permettant de modifier l'orientation du robot
    public void tourner(float degres) {

        // Ajouter l'angle de rotation à l'orientation actuelle
        cap += degres;

        // Ramener l'angle dans l'intervalle [-180°, 180°]
        while (cap > 180.0f) {
            cap -= 360.0f;
        }

        // Corriger les angles inférieurs ou égaux à -180°
        while (cap <= -180.0f) {
            cap += 360.0f;
        }
    }

    // Méthode permettant de mettre à jour la position du robot
    // lorsqu'il avance d'une certaine distance
    public void avancer(float metres) {

        // Convertir l'orientation actuelle de degrés en radians
        double c = Math.toRadians(cap);

        // Mettre à jour la coordonnée horizontale selon le déplacement
        x += metres * (float) Math.cos(c);

        // Mettre à jour la coordonnée verticale selon le déplacement
        y += metres * (float) Math.sin(c);
    }

    // Méthode permettant de calculer l'angle nécessaire
    // pour se diriger vers un point donné
    public float angleVers(float px, float py) {

        // Calculer l'angle de direction vers le point cible
        // à partir des coordonnées actuelles et des coordonnées du point
        double cible = Math.toDegrees(Math.atan2(py - y, px - x));

        // Calculer l'angle relatif entre la direction actuelle et la cible
        float rel = (float) (cible - cap);

        // Ramener l'angle relatif dans l'intervalle [-180°, 180°]
        while (rel > 180.0f) {
            rel -= 360.0f;
        }

        // Corriger les angles inférieurs ou égaux à -180°
        while (rel <= -180.0f) {
            rel += 360.0f;
        }

        // Retourner l'angle de rotation nécessaire pour atteindre la cible
        return rel;
    }

    // Méthode permettant de calculer la distance entre le robot
    // et un point dont les coordonnées sont connues
    public float distanceVers(float px, float py) {

        // Calculer la différence entre les coordonnées horizontales
        float dx = px - x;

        // Calculer la différence entre les coordonnées verticales
        float dy = py - y;

        // Calculer et retourner la distance euclidienne entre les deux points
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // Méthode permettant de restaurer une position et une orientation données
    public void restaurer(float x, float y, float cap) {

        // Restaurer la coordonnée horizontale
        this.x = x;

        // Restaurer la coordonnée verticale
        this.y = y;

        // Ramener l'orientation dans l'intervalle [-180°, 180°]
        while (cap > 180.0f) {
            cap -= 360.0f;
        }

        // Corriger les angles inférieurs ou égaux à -180°
        while (cap <= -180.0f) {
            cap += 360.0f;
        }

        // Enregistrer l'orientation normalisée
        this.cap = cap;
    }

    // Méthode permettant de remettre à zéro la position du robot
    public void reinitialiser() {

        // Réinitialiser la coordonnée horizontale
        x = 0.0f;

        // Réinitialiser la coordonnée verticale
        y = 0.0f;

        // Réinitialiser l'orientation du robot
        cap = 0.0f;
    }

    // Méthode permettant de recalculer la position du robot
    // à partir de la position d'un point de référence et d'une distance
    public void recaler(float px, float py, float distance) {

        // Convertir l'orientation actuelle de degrés en radians
        double c = Math.toRadians(cap);

        // Calculer la coordonnée horizontale du robot
        // en tenant compte de sa distance au point de référence
        x = px - distance * (float) Math.cos(c);

        // Calculer la coordonnée verticale du robot
        // en tenant compte de sa distance au point de référence
        y = py - distance * (float) Math.sin(c);
    }
}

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



































