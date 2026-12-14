package com.kaelys.player;

import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.kaelys.world.World;

public class PlayerController implements ActionListener {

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

    private final World monde;
    private final Camera cam;

    private final Vector3f position = new Vector3f(); // position des PIEDS
    private final Vector3f vitesse = new Vector3f();
    private boolean auSol = false;

    private boolean avant, arriere, gauche, droite, saut, course;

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

        reapparaitre();
    }

    /** Place le joueur au centre du monde, sur le sol. */
    public void reapparaitre() {
        position.set(0.5f, monde.hauteurSol(0, 0) + 0.01f, 0.5f);
        vitesse.set(0, 0, 0);
    }

    @Override
    public void onAction(String nom, boolean appuye, float tpf) {
        switch (nom) {
            case "Avant":   avant = appuye;   break;
            case "Arriere": arriere = appuye; break;
            case "Gauche":  gauche = appuye;  break;
            case "Droite":  droite = appuye;  break;
            case "Saut":    saut = appuye;    break;
            case "Course":  course = appuye;  break;
        }
    }

    /** À appeler à chaque image depuis simpleUpdate. */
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

    public Vector3f getPosition() {
        return position;
    }

    public boolean isAuSol() {
        return auSol;
    }
}