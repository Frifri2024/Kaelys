package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.system.AppSettings;
import com.kaelys.ecrans.MenuState;
import com.kaelys.ecrans.PanoramaState;
import com.kaelys.ecrans.Ui;
import com.kaelys.discord.Discord;
import com.simsilica.lemur.GuiGlobals;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public class Main extends SimpleApplication {

    public Main() {
        // Pas de flyCam : c'est notre joueur qui gère la caméra. On garde juste le compteur d'images.
        super(new StatsAppState());
    }

    public static void main(String[] args) throws Exception {
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Kaelys");
        settings.setResolution(1280, 720);
        settings.setSamples(4);         // bords plus lisses (anti-crénelage)
        settings.setVSync(true);        // pas de déchirement de l'image
        settings.setGammaCorrection(false); // les couleurs exactes, sans effet "délavé"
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
        setDisplayStatView(false);
        setDisplayFps(false);

        // Échap ne ferme plus le jeu : il sert au menu pause
        inputManager.deleteMapping(INPUT_MAPPING_EXIT);

        // L'interface (Lemur + notre style pixel)
        GuiGlobals.initialize(this);
        Ui.initialiser(assetManager);

        // Le menu, avec le paysage animé derrière
        stateManager.attach(new PanoramaState());
        stateManager.attach(new MenuState());
    }

    @Override
    public void simpleUpdate(float tpf) {
        Discord.update(tpf); // réessaie de se connecter si Discord s'ouvre pendant qu'on joue
    }

    @Override
    public void destroy() {
        super.destroy();      // ferme les écrans (et sauvegarde la partie en cours)
        Discord.fermer();     // Discord retire "Joue à Kaelys"
    }
}