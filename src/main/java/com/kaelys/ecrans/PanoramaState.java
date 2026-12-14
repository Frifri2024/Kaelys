package com.kaelys.ecrans;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import com.kaelys.rendu.Ciel;
import com.kaelys.rendu.MateriauVoxel;
import com.kaelys.rendu.Nuages;
import com.kaelys.world.ChunkRenderer;
import com.kaelys.world.World;

/** Le décor derrière le menu : un monde au coucher du soleil, que la caméra survole lentement. */
public class PanoramaState extends BaseAppState {

    private static final long GRAINE = "Kaelys".hashCode(); // toujours le même beau paysage
    private static final float VITESSE_ROTATION = 0.035f;   // radians par seconde

    private final Node scene = new Node("Panorama");
    private Camera cam;
    private Ciel ciel;
    private Nuages nuages;
    private float angle = 0.6f;
    private float hauteurCamera;

    @Override
    protected void initialize(Application application) {
        SimpleApplication app = (SimpleApplication) application;
        cam = app.getCamera();

        ciel = new Ciel(app.getAssetManager(), Ciel.CREPUSCULE, new Vector3f(0.4f, 0.12f, 1f));
        scene.attachChild(ciel.getSpatial());

        World monde = new World(GRAINE);
        monde.generer(4);
        new ChunkRenderer(monde, scene,
                MateriauVoxel.opaque(app.getAssetManager(), ciel.getCouleurBrouillard(), 22f, 66f))
                .afficherTout();

        nuages = new Nuages(MateriauVoxel.transparent(app.getAssetManager(), ciel.getCouleurBrouillard(), 60f, 260f), GRAINE);
        scene.attachChild(nuages.getNoeud());

        hauteurCamera = monde.hauteurSol(0, 0) + 16f;
        cam.setFrustumPerspective(65f, (float) cam.getWidth() / cam.getHeight(), 0.1f, 1000f);
        app.getViewPort().setBackgroundColor(ciel.getCouleurBrouillard());
    }

    @Override
    public void update(float tpf) {
        // La caméra tourne doucement sur elle-même et regarde l'horizon
        angle += VITESSE_ROTATION * tpf;
        Vector3f position = new Vector3f(FastMath.cos(angle) * 4f, hauteurCamera, FastMath.sin(angle) * 4f);
        Vector3f regard = new Vector3f(FastMath.cos(angle + 1.2f), -0.22f, FastMath.sin(angle + 1.2f));
        cam.setLocation(position);
        cam.lookAtDirection(regard.normalizeLocal(), Vector3f.UNIT_Y);

        ciel.suivre(cam);
        nuages.update(tpf, position);
    }

    @Override
    protected void cleanup(Application application) {
    }

    @Override
    protected void onEnable() {
        ((SimpleApplication) getApplication()).getRootNode().attachChild(scene);
    }

    @Override
    protected void onDisable() {
        scene.removeFromParent();
    }
}