package com.kaelys.player;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.kaelys.rendu.Cubes;
import com.kaelys.world.BlockType;

/**
 * La main du joueur, en bas à droite de l'écran, avec le bloc choisi dedans.
 * Elle est dessinée dans sa propre "vue", par-dessus le monde : comme ça elle ne
 * rentre jamais dans les murs quand on s'en approche.
 */
public class MainJoueur {

    // Les couleurs de la main (la manche reprend le violet de Kaelys)
    private static final ColorRGBA MANCHE = new ColorRGBA(0.33f, 0.34f, 0.72f, 1f);
    private static final ColorRGBA POIGNET = new ColorRGBA(1.00f, 0.83f, 0.50f, 1f);
    private static final ColorRGBA PEAU = new ColorRGBA(0.96f, 0.76f, 0.60f, 1f);

    // Position de repos de la main, vue depuis les yeux : x négatif = à droite, y négatif = en bas, z = devant
    private static final Vector3f REPOS = new Vector3f(-0.30f, -0.25f, 0.55f);
    private static final float TAILLE = 0.55f; // la taille de toute la main
    private static final Quaternion ORIENTATION = new Quaternion().fromAngles(-0.25f, 0.30f, 0.12f);

    private static final float DUREE_COUP = 0.28f;      // un coup de main (casser, poser)
    private static final float DUREE_CHANGEMENT = 0.30f; // baisser puis remonter la main pour changer de bloc

    private final RenderManager renderManager;
    private final ViewPort vue;
    private final Camera cam;
    private final Node racine = new Node("Main du joueur"); // suit la caméra
    private final Node bras = new Node("Bras");             // c'est lui qu'on anime
    private final Geometry bloc;

    private BlockType blocAffiche;
    private float temps = 0;
    private float phaseMarche = 0;
    private float amplitudeMarche = 0;
    private float coup = -1;         // -1 = pas de coup en cours, sinon de 0 à 1
    private float changement = 1;    // 1 = pas de changement en cours
    private float pulsation = 0;     // la main "avale" un éclat
    private final Vector3f dernierePosition = new Vector3f();

    public MainJoueur(AssetManager assets, RenderManager renderManager, Camera cam, BlockType blocDepart) {
        this.renderManager = renderManager;
        this.cam = cam;

        // Une vue en plus, dessinée après le monde, qui efface seulement la profondeur :
        // la main passe donc toujours devant les blocs
        vue = renderManager.createMainView("Vue de la main", cam);
        vue.setClearFlags(false, true, false);
        vue.attachScene(racine);

        Material mat = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setBoolean("VertexColor", true);

        // Le bras : une longue manche, un poignet doré, puis la main
        Geometry manche = new Geometry("Manche", Cubes.pave(0.16f, 0.16f, 0.40f, MANCHE));
        manche.setLocalTranslation(0, 0, -0.31f);
        Geometry poignet = new Geometry("Poignet", Cubes.pave(0.185f, 0.185f, 0.05f, POIGNET));
        poignet.setLocalTranslation(0, 0, -0.09f);
        Geometry main = new Geometry("Main", Cubes.pave(0.16f, 0.15f, 0.15f, PEAU));
        main.setLocalTranslation(0, 0, 0);
        for (Geometry g : new Geometry[] {manche, poignet, main}) {
            g.setMaterial(mat);
            bras.attachChild(g);
        }

        // Le bloc tenu, posé dans la main et tourné pour qu'on voie trois faces
        bloc = new Geometry("Bloc tenu");
        bloc.setMaterial(mat);
        bloc.setLocalTranslation(0.02f, 0.15f, 0.06f);
        bloc.setLocalRotation(new Quaternion().fromAngles(0.15f, 0.75f, 0));
        bras.attachChild(bloc);
        changerBloc(blocDepart);

        bras.setLocalRotation(ORIENTATION);
        racine.attachChild(bras);
    }

    /** Lance un coup de main (quand on pose un bloc). */
    public void geste() {
        coup = 0;
    }

    /** Un éclat du bloc cassé arrive dans la main : elle "pulse". */
    public void absorber() {
        pulsation = 1;
    }

    /** La position de la main dans le monde (là où les éclats sont aspirés). */
    public Vector3f getPositionMonde() {
        return cam.getLocation().add(cam.getRotation().mult(REPOS));
    }

    /** À chaque image. "frappe" = on maintient le clic pour casser. */
    public void update(float tpf, BlockType blocChoisi, boolean frappe, Vector3f positionJoueur, boolean auSol) {
        temps += tpf;

        // 1. Changer de bloc : la main descend, le bloc change en bas, puis elle remonte
        if (blocChoisi != blocAffiche && changement >= 1) changement = 0;
        if (changement < 1) {
            changement = Math.min(1, changement + tpf / DUREE_CHANGEMENT);
            if (changement >= 0.5f && blocChoisi != blocAffiche) changerBloc(blocChoisi);
        }

        // 2. Balancement quand on marche (seulement au sol)
        float distance = new Vector3f(positionJoueur.x - dernierePosition.x, 0,
                positionJoueur.z - dernierePosition.z).length();
        dernierePosition.set(positionJoueur);
        if (distance > 1f) distance = 0; // téléportation (chargement) : on ignore
        boolean marche = auSol && distance / Math.max(tpf, 0.001f) > 0.5f;
        amplitudeMarche += ((marche ? 1f : 0f) - amplitudeMarche) * Math.min(1f, tpf * 8f);
        phaseMarche += distance * 2.4f;

        // 3. Le coup de main : il se répète tant qu'on maintient le clic
        if (frappe && coup < 0) coup = 0;
        if (coup >= 0) {
            coup += tpf / DUREE_COUP;
            if (coup >= 1) coup = frappe ? 0 : -1;
        }

        pulsation = Math.max(0, pulsation - tpf * 6f);

        // 4. On combine tout ça
        float s = coup >= 0 ? FastMath.sin(FastMath.PI * coup) : 0;      // 0 -> 1 -> 0
        float baisse = changement < 1 ? FastMath.sin(FastMath.PI * changement) : 0;

        Vector3f position = REPOS.clone();
        position.addLocal(FastMath.cos(phaseMarche) * 0.03f * amplitudeMarche,
                -FastMath.abs(FastMath.sin(phaseMarche)) * 0.035f * amplitudeMarche, 0);
        position.y += FastMath.sin(temps * 1.7f) * 0.006f;               // la respiration
        position.addLocal(0.07f * s, -0.03f * s, 0.10f * s);             // le coup vers l'avant
        position.y -= 0.40f * baisse;                                    // changement de bloc
        bras.setLocalTranslation(position);

        Quaternion rotation = ORIENTATION.clone();
        rotation.multLocal(new Quaternion().fromAngles(0.85f * s, 0.15f * s, -0.15f * s));
        bras.setLocalRotation(rotation);
        bras.setLocalScale(TAILLE * (1f + 0.10f * pulsation));

        // 5. La main suit la caméra
        racine.setLocalTranslation(cam.getLocation());
        racine.setLocalRotation(cam.getRotation());
        racine.updateLogicalState(tpf);
        racine.updateGeometricState(); // une vue à nous : c'est à nous de la mettre à jour
    }

    /** Retire la main (quand on revient au menu). */
    public void detacher() {
        renderManager.removeMainView(vue);
    }

    private void changerBloc(BlockType type) {
        blocAffiche = type;
        bloc.setMesh(Cubes.cube(0.24f, type.getCouleur()));
    }
}