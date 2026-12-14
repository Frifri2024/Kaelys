package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.Box;
import com.jme3.system.AppSettings;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public class Main extends SimpleApplication {

    private Geometry cube;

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
        flyCam.setMoveSpeed(10f);

        cube = new Geometry("Cube", new Box(1, 1, 1));
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", new ColorRGBA(0.38f, 0.83f, 0.35f, 1f)); // vert herbe
        cube.setMaterial(mat);
        rootNode.attachChild(cube);
    }

    @Override
    public void simpleUpdate(float tpf) {
        cube.rotate(0, tpf, 0);
    }
}