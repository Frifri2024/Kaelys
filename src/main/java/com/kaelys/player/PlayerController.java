package com.kaelys.player;

import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.kaelys.world.World;

public class PlayerController implements ActionListener, AnalogListener {

    // Taille du joueur (en blocs)
    private static final float DEMI_LARGEUR = 0.3f;
    private static final float TAILLE = 1.8f;
    private static final float HAUTEUR_YEUX = 1.62f;

    // Réglages du mouvement
    private static final float VITESSE_MARCHE = 4.5f;
    private static final float VITESSE_COURSE = 7.0f;
    private static final float GRAVITE = 28f;
    private static final float FORCE_SAUT = 9f;   // assez pour monter sur 1 bloc
    private static final float CHUTE_MAX = 50f;
    private static final float SENSIBILITE = 1.0f; // sensibilité de la souris

    private final World monde;
    private final Camera cam;

    private final Vector3f position = new Vector3f(); // position des PIEDS
    private final Vector3f vitesse = new Vector3f();
    private boolean auSol = false;
    private float lacet = 0;   // regard gauche/droite (en radians)
    private float tangage = 0; // regard haut/bas (en radians)

    private boolean avant, arriere, gauche, droite, saut, course;
    private boolean actif = true; // false pendant la pause

    public PlayerController(World monde, Camera cam, InputManager input) {
        this.monde = monde;
        this.cam = cam;

        // Codes physiques : W/A/S/D = Z/Q/S/D sur un clavier AZERTY
        input.addMapping("Avant", new KeyTrigger(KeyInput.KEY_W));
        input.addMapping("Arriere", new KeyTrigger(KeyInput.KEY_S));
        input.addMapping("Gauche", new KeyTrigger(KeyInput.KEY_A));
        input.addMapping("Droite", new KeyTrigger(KeyInput.KEY_D));
        input.addMapping("Saut", new KeyTrigger(KeyInput.KEY_SPACE));
        input.addMapping("Course", new KeyTrigger(KeyInput.KEY_LSHIFT));
        input.addListener(this, "Avant", "Arriere", "Gauche", "Droite", "Saut", "Course");

        // La souris pour regarder autour
        input.addMapping("RegardGauche", new MouseAxisTrigger(MouseInput.AXIS_X, true));
        input.addMapping("RegardDroite", new MouseAxisTrigger(MouseInput.AXIS_X, false));
        input.addMapping("RegardHaut", new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        input.addMapping("RegardBas", new MouseAxisTrigger(MouseInput.AXIS_Y, true));
        input.addListener(this, "RegardGauche", "RegardDroite", "RegardHaut", "RegardBas");
        input.setCursorVisible(false); // la souris est "capturée" par le jeu

        reapparaitre();
    }

    /** Retire les touches du joueur (quand on revient au menu). */
    public void detacher(InputManager input) {
        for (String nom : new String[] {"Avant", "Arriere", "Gauche", "Droite", "Saut", "Course",
                "RegardGauche", "RegardDroite", "RegardHaut", "RegardBas"}) {
            input.deleteMapping(nom);
        }
        input.removeListener(this);
    }

    /** Place le joueur au centre du monde, sur le sol. */
    public void reapparaitre() {
        position.set(0.5f, monde.hauteurSol(0, 0) + 0.01f, 0.5f);
        vitesse.set(0, 0, 0);
    }

    /** Active ou désactive les commandes (pendant la pause, le joueur ne bouge plus). */
    public void setActif(boolean actif) {
        this.actif = actif;
        avant = arriere = gauche = droite = saut = course = false; // on relâche toutes les touches
    }

    @Override
    public void onAction(String nom, boolean appuye, float tpf) {
        if (!actif) return;
        switch (nom) {
            case "Avant":   avant = appuye;   break;
            case "Arriere": arriere = appuye; break;
            case "Gauche":  gauche = appuye;  break;
            case "Droite":  droite = appuye;  break;
            case "Saut":    saut = appuye;    break;
            case "Course":  course = appuye;  break;
        }
    }

    @Override
    public void onAnalog(String nom, float valeur, float tpf) {
        if (!actif) return;
        switch (nom) {
            case "RegardGauche": lacet += valeur * SENSIBILITE;   break;
            case "RegardDroite": lacet -= valeur * SENSIBILITE;   break;
            case "RegardHaut":   tangage -= valeur * SENSIBILITE; break;
            case "RegardBas":    tangage += valeur * SENSIBILITE; break;
        }
        // On bloque juste avant la verticale, pour ne pas faire un salto avec la tête
        tangage = FastMath.clamp(tangage, -FastMath.HALF_PI + 0.01f, FastMath.HALF_PI - 0.01f);
        cam.setRotation(new Quaternion().fromAngles(tangage, lacet, 0));
    }

    /** À appeler à chaque image. */
    public void update(float tpf) {
        tpf = Math.min(tpf, 0.05f); // évite les gros sauts si le jeu lag

        // 1. Direction voulue, à plat (on ignore si la caméra regarde en haut ou en bas)
        Vector3f devant = cam.getDirection().clone().setY(0).normalizeLocal();
        Vector3f cote = cam.getLeft().clone().setY(0).normalizeLocal();
        Vector3f dir = new Vector3f();
        if (avant)   dir.addLocal(devant);
        if (arriere) dir.subtractLocal(devant);
        if (gauche)  dir.addLocal(cote);
        if (droite)  dir.subtractLocal(cote);
        if (dir.lengthSquared() > 0) dir.normalizeLocal();

        float v = course ? VITESSE_COURSE : VITESSE_MARCHE;
        vitesse.x = dir.x * v;
        vitesse.z = dir.z * v;

        // 2. Gravité et saut
        vitesse.y = Math.max(vitesse.y - GRAVITE * tpf, -CHUTE_MAX);
        if (saut && auSol) vitesse.y = FORCE_SAUT;

        // 3. Déplacement en petits pas, axe par axe, pour ne jamais traverser un bloc
        Vector3f deplacement = vitesse.mult(tpf);
        float plusGrand = Math.max(Math.abs(deplacement.x), Math.max(Math.abs(deplacement.y), Math.abs(deplacement.z)));
        int pas = Math.max(1, (int) Math.ceil(plusGrand / 0.4f));
        auSol = false;
        for (int i = 0; i < pas; i++) {
            deplacerX(deplacement.x / pas);
            deplacerZ(deplacement.z / pas);
            deplacerY(deplacement.y / pas);
        }

        // 4. Tombé hors du monde ? On revient au départ
        if (position.y < -30) reapparaitre();

        // 5. La caméra suit les yeux du joueur
        cam.setLocation(position.add(0, HAUTEUR_YEUX, 0));
    }

    private void deplacerX(float dx) {
        if (dx == 0) return;
        position.x += dx;
        if (enCollision()) {
            if (dx > 0) position.x = (float) Math.floor(position.x + DEMI_LARGEUR) - DEMI_LARGEUR - 0.001f;
            else        position.x = (float) Math.floor(position.x - DEMI_LARGEUR) + 1 + DEMI_LARGEUR + 0.001f;
            vitesse.x = 0;
        }
    }

    private void deplacerZ(float dz) {
        if (dz == 0) return;
        position.z += dz;
        if (enCollision()) {
            if (dz > 0) position.z = (float) Math.floor(position.z + DEMI_LARGEUR) - DEMI_LARGEUR - 0.001f;
            else        position.z = (float) Math.floor(position.z - DEMI_LARGEUR) + 1 + DEMI_LARGEUR + 0.001f;
            vitesse.z = 0;
        }
    }

    private void deplacerY(float dy) {
        if (dy == 0) return;
        position.y += dy;
        if (enCollision()) {
            if (dy < 0) {
                position.y = (float) Math.floor(position.y) + 1; // posé sur le bloc
                auSol = true;
            } else {
                position.y = (float) Math.floor(position.y + TAILLE) - TAILLE - 0.001f; // tête contre un plafond
            }
            vitesse.y = 0;
        }
    }

    /** Est-ce que la "boîte" du joueur touche un bloc solide ? */
    private boolean enCollision() {
        int minX = (int) Math.floor(position.x - DEMI_LARGEUR);
        int maxX = (int) Math.floor(position.x + DEMI_LARGEUR);
        int minY = (int) Math.floor(position.y);
        int maxY = (int) Math.floor(position.y + TAILLE);
        int minZ = (int) Math.floor(position.z - DEMI_LARGEUR);
        int maxZ = (int) Math.floor(position.z + DEMI_LARGEUR);

        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++)
                for (int z = minZ; z <= maxZ; z++)
                    if (monde.getBloc(x, y, z).isSolide()) return true;
        return false;
    }

    /** Est-ce que le joueur occupe ce bloc ? (pour ne pas poser un bloc sur soi) */
    public boolean occupe(int bx, int by, int bz) {
        return bx >= (int) Math.floor(position.x - DEMI_LARGEUR) && bx <= (int) Math.floor(position.x + DEMI_LARGEUR)
                && by >= (int) Math.floor(position.y)                && by <= (int) Math.floor(position.y + TAILLE)
                && bz >= (int) Math.floor(position.z - DEMI_LARGEUR) && bz <= (int) Math.floor(position.z + DEMI_LARGEUR);
    }

    /** Place le joueur à une position et un regard précis (au chargement d'une partie). */
    public void placer(float x, float y, float z, float lacet, float tangage) {
        position.set(x, y, z);
        vitesse.set(0, 0, 0);
        this.lacet = lacet;
        this.tangage = tangage;
        cam.setRotation(new Quaternion().fromAngles(tangage, lacet, 0));
    }

    public float getLacet() {
        return lacet;
    }

    public float getTangage() {
        return tangage;
    }

    public Vector3f getPosition() {
        return position;
    }

    public boolean isAuSol() {
        return auSol;
    }
}