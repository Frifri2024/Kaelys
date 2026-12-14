package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.font.BitmapText;
import com.jme3.math.ColorRGBA;
import com.jme3.system.AppSettings;
import com.kaelys.player.BlockInteraction;
import com.kaelys.player.PlayerController;
import com.kaelys.save.Sauvegarde;
import com.kaelys.world.ChunkRenderer;
import com.kaelys.world.World;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;

public class Main extends SimpleApplication {

    private static final int RAYON = 4;                    // 4 => 9 x 9 chunks
    private static final String NOM_PARTIE = "Mon monde";  // en attendant le menu
    private static final float INTERVALLE_AUTO = 60f;      // sauvegarde auto toutes les 60 s

    private Sauvegarde sauvegarde;
    private World monde;
    private ChunkRenderer rendu;
    private PlayerController joueur;
    private BlockInteraction interaction;
    private BitmapText texteBloc;
    private float tempsDepuisSauvegarde = 0;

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

        // 1. Charger la partie si elle existe, sinon en créer une nouvelle
        try {
            if (Sauvegarde.existe(NOM_PARTIE)) {
                sauvegarde = Sauvegarde.charger(NOM_PARTIE);
                System.out.println("Partie chargée : " + NOM_PARTIE);
            } else {
                sauvegarde = Sauvegarde.creer(NOM_PARTIE, new Random().nextLong());
                System.out.println("Nouvelle partie : " + NOM_PARTIE);
            }
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger la partie " + NOM_PARTIE, e);
        }

        // 2. Le monde (avec les blocs modifiés) et son affichage
        monde = new World(sauvegarde.getGraine(), sauvegarde.getModifications());
        monde.generer(RAYON);
        rendu = new ChunkRenderer(monde, rootNode, assetManager);
        rendu.afficherTout();

        // 3. Champ de vision 70°, et on ne coupe pas les blocs très proches des yeux
        cam.setFrustumPerspective(70f, (float) cam.getWidth() / cam.getHeight(), 0.05f, 1000f);

        // 4. Le joueur (remis là où il était), et l'interaction avec les blocs
        joueur = new PlayerController(monde, cam, inputManager);
        if (sauvegarde.isPositionConnue()) {
            joueur.placer(sauvegarde.getJoueurX(), sauvegarde.getJoueurY(), sauvegarde.getJoueurZ(),
                    sauvegarde.getLacet(), sauvegarde.getTangage());
        }
        interaction = new BlockInteraction(monde, joueur, cam, inputManager, assetManager, rootNode);

        // 5. L'interface : viseur, bloc sélectionné, nom de la partie et graine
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
        texteGraine.setText(sauvegarde.getNom() + "   -   Graine : " + sauvegarde.getGraine());
        texteGraine.setLocalTranslation(10, cam.getHeight() - 10, 0);
        guiNode.attachChild(texteGraine);
    }

    @Override
    public void simpleUpdate(float tpf) {
        joueur.update(tpf);
        interaction.update();
        rendu.mettreAJour();
        texteBloc.setText("Bloc : " + interaction.getBlocSelectionne() + "   (touches 1 à 5)");

        // Sauvegarde automatique
        tempsDepuisSauvegarde += tpf;
        if (tempsDepuisSauvegarde >= INTERVALLE_AUTO) {
            sauvegarder();
            tempsDepuisSauvegarde = 0;
        }
    }

    private void sauvegarder() {
        if (sauvegarde == null || monde == null || joueur == null) return; // jeu pas encore prêt
        try {
            sauvegarde.enregistrer(monde, joueur);
        } catch (IOException e) {
            System.err.println("Erreur pendant la sauvegarde : " + e.getMessage());
        }
    }

    /** Appelée quand le jeu se ferme (Échap ou la croix de la fenêtre). */
    @Override
    public void destroy() {
        sauvegarder();
        super.destroy();
    }
}