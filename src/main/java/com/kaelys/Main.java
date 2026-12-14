package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.font.BitmapText;
import com.jme3.math.ColorRGBA;
import com.jme3.system.AppSettings;
import com.kaelys.player.BlockInteraction;
import com.kaelys.player.PlayerController;
import com.kaelys.world.ChunkRenderer;
import com.kaelys.world.World;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.Random;

public class Main extends SimpleApplication {

    private long graine; // tirée au hasard à chaque lancement
    private static final int RAYON = 4;        // 4 => 9 x 9 chunks

    private ChunkRenderer rendu;
    private PlayerController joueur;
    private BlockInteraction interaction;
    private BitmapText texteBloc;

    public Main() {
        // On démarre SANS la flyCam : c'est notre joueur qui gère la caméra et la souris
        super(new StatsAppState());
    }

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
        setDisplayStatView(false); // cache les statistiques de jME (on garde les FPS)

        // 1. Le monde et son affichage
        graine = new Random().nextLong();
        System.out.println("Graine du monde : " + graine);
        World monde = new World(graine);
        monde.generer(RAYON);
        rendu = new ChunkRenderer(monde, rootNode, assetManager);
        rendu.afficherTout();

        // 2. Champ de vision 70°, et on ne coupe pas les blocs très proches des yeux
        cam.setFrustumPerspective(70f, (float) cam.getWidth() / cam.getHeight(), 0.05f, 1000f);

        // 3. Le joueur, et l'interaction avec les blocs
        joueur = new PlayerController(monde, cam, inputManager);
        interaction = new BlockInteraction(monde, joueur, cam, inputManager, assetManager, rootNode);

        // 4. L'interface : viseur au centre + bloc sélectionné en bas à gauche
        BitmapText viseur = new BitmapText(guiFont);
        viseur.setText("+");
        viseur.setSize(guiFont.getCharSet().getRenderedSize() * 2);
        viseur.setLocalTranslation((cam.getWidth() - viseur.getLineWidth()) / 2f,
                (cam.getHeight() + viseur.getLineHeight()) / 2f, 0);
        guiNode.attachChild(viseur);

        texteBloc = new BitmapText(guiFont);
        texteBloc.setLocalTranslation(10, 60, 0);
        guiNode.attachChild(texteBloc);
        BitmapText texteGraine = new BitmapText(guiFont);
        texteGraine.setText("Graine : " + graine);
        texteGraine.setLocalTranslation(10, cam.getHeight() - 10, 0);
        guiNode.attachChild(texteGraine);
    }

    @Override
    public void simpleUpdate(float tpf) {
        joueur.update(tpf);
        interaction.update();
        rendu.mettreAJour();
        texteBloc.setText("Bloc : " + interaction.getBlocSelectionne() + "   (touches 1 à 5)");
    }
}