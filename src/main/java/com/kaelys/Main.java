package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.input.CameraInput;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.system.AppSettings;
import com.kaelys.player.PlayerController;
import com.kaelys.world.Chunk;
import com.kaelys.world.ChunkMesher;
import com.kaelys.world.World;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public class Main extends SimpleApplication {

    private static final long GRAINE = 12345L; // change-la pour un autre monde
    private static final int RAYON = 4;        // 4 => 9 x 9 chunks

    private PlayerController joueur;

    public static void main(String[] args) throws Exception {
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Kaelys");
        settings.setResolution(1280, 720);
        settings.setIcons(new BufferedImage[] {
                ImageIO.read(Main.class.getResource("/icone/kaelys-256.png")),
                ImageIO.read(Main.class.getResource("/icone/kaelys-128.png")),
                ImageIO.read(Main.class.getResource("/icone/kaelys-64.png")),
                ImageIO.read(Main.class.getResource("/icone/kaelys-32.png")),
                ImageIO.read(Main.class.getResource("/icone/kaelys-16.png"))
        });

        Main app = new Main();
        app.setSettings(settings);
        app.setShowSettings(false); // pas de fenêtre de config au lancement
        app.start();
    }

    @Override
    public void simpleInitApp() {
        viewPort.setBackgroundColor(new ColorRGBA(0.45f, 0.65f, 0.95f, 1f)); // ciel bleu

        // 1. Génération du monde
        World monde = new World(GRAINE);
        monde.generer(RAYON);

        // 2. Un seul matériau partagé par tous les chunks
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setBoolean("VertexColor", true);

        // 3. Un objet 3D par chunk, placé à sa position dans le monde
        for (Chunk chunk : monde.getChunks()) {
            Geometry geo = new Geometry("Chunk " + chunk.getCx() + "," + chunk.getCz(),
                    ChunkMesher.construire(monde, chunk));
            geo.setMaterial(mat);
            geo.setLocalTranslation(chunk.getCx() * Chunk.LARGEUR, 0, chunk.getCz() * Chunk.LARGEUR);
            rootNode.attachChild(geo);
        }

        // 4. La flyCam ne sert plus qu'à tourner la tête avec la souris :
        //    on supprime ses touches de déplacement (c'est le joueur qui bouge maintenant)
        for (String touche : new String[] {
                CameraInput.FLYCAM_FORWARD, CameraInput.FLYCAM_BACKWARD,
                CameraInput.FLYCAM_STRAFELEFT, CameraInput.FLYCAM_STRAFERIGHT,
                CameraInput.FLYCAM_RISE, CameraInput.FLYCAM_LOWER,
                CameraInput.FLYCAM_ZOOMIN, CameraInput.FLYCAM_ZOOMOUT }) {
            inputManager.deleteMapping(touche);
        }
        // Champ de vision 70°, et on ne coupe pas les blocs très proches des yeux
        cam.setFrustumPerspective(70f, (float) cam.getWidth() / cam.getHeight(), 0.05f, 1000f);

        // 5. Le joueur
        joueur = new PlayerController(monde, cam, inputManager);
    }

    @Override
    public void simpleUpdate(float tpf) {
        joueur.update(tpf);
    }
}