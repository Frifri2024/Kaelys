package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.system.AppSettings;
import com.kaelys.world.Chunk;
import com.kaelys.world.ChunkMesher;
import com.kaelys.world.World;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public class Main extends SimpleApplication {

    private static final long GRAINE = 12345L; // change-la pour un autre monde
    private static final int RAYON = 4;        // 4 => 9 x 9 chunks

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
        flyCam.setMoveSpeed(30f);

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

        // Caméra en hauteur, qui regarde le centre du monde
        cam.setLocation(new Vector3f(0, 70, -90));
        cam.lookAt(new Vector3f(0, 25, 0), Vector3f.UNIT_Y);
    }
}