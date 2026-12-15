package com.kaelys.ecrans;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.ui.Picture;
import com.kaelys.player.BlockInteraction;
import com.kaelys.player.MainJoueur;
import com.kaelys.player.PlayerController;
import com.kaelys.rendu.Ciel;
import com.kaelys.rendu.MateriauVoxel;
import com.kaelys.rendu.Nuages;
import com.kaelys.save.Sauvegarde;
import com.kaelys.world.ChunkRenderer;
import com.kaelys.world.World;
import com.kaelys.discord.Discord;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.Insets3f;
import com.simsilica.lemur.Label;

import java.io.IOException;

/** L'écran de jeu : le monde, le joueur, l'interface et le menu pause (Échap). */
public class JeuState extends BaseAppState implements ActionListener {

    private static final int RAYON = 4;               // 4 => 9 x 9 chunks
    private static final float INTERVALLE_AUTO = 60f; // sauvegarde auto toutes les 60 s

    private final Sauvegarde sauvegarde;
    private final Node scene = new Node("Jeu");
    private final Node interfaceJeu = new Node("Interface du jeu");
    private final Node menuPause = new Node("Pause");

    private SimpleApplication app;
    private InputManager input;
    private Camera cam;
    private World monde;
    private ChunkRenderer rendu;
    private Ciel ciel;
    private Nuages nuages;
    private PlayerController joueur;
    private MainJoueur main;
    private BlockInteraction interaction;
    private BarreBlocs barre;
    private Fondu fondu;
    private boolean enPause = false;
    private boolean enTrainDeQuitter = false;
    private float tempsDepuisSauvegarde = 0;

    public JeuState(Sauvegarde sauvegarde) {
        this.sauvegarde = sauvegarde;
    }

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
        input = app.getInputManager();
        cam = app.getCamera();
        float largeur = cam.getWidth(), hauteur = cam.getHeight();

        // 1. Le ciel, le monde et les nuages
        ciel = new Ciel(app.getAssetManager(), Ciel.JOUR, new Vector3f(0.5f, 0.45f, 0.7f));
        scene.attachChild(ciel.getSpatial());
        app.getViewPort().setBackgroundColor(ciel.getCouleurBrouillard());

        monde = new World(sauvegarde.getGraine(), sauvegarde.getModifications());
        monde.generer(RAYON);
        rendu = new ChunkRenderer(monde, scene,
                MateriauVoxel.opaque(app.getAssetManager(), ciel.getCouleurBrouillard(), 45f, 95f));
        rendu.afficherTout();

        nuages = new Nuages(MateriauVoxel.transparent(app.getAssetManager(), ciel.getCouleurBrouillard(), 80f, 280f),
                sauvegarde.getGraine());
        scene.attachChild(nuages.getNoeud());
        app.getRootNode().attachChild(scene);

        cam.setFrustumPerspective(70f, largeur / hauteur, 0.05f, 1000f);

        // 2. Le joueur (remis là où il était) et l'interaction avec les blocs
        GuiGlobals.getInstance().setCursorEventsEnabled(false);
        joueur = new PlayerController(monde, cam, input);
        if (sauvegarde.isPositionConnue()) {
            joueur.placer(sauvegarde.getJoueurX(), sauvegarde.getJoueurY(), sauvegarde.getJoueurZ(),
                    sauvegarde.getLacet(), sauvegarde.getTangage());
        }
        interaction = new BlockInteraction(monde, joueur, cam, input, app.getAssetManager(), scene);
        main = new MainJoueur(app.getAssetManager(), app.getRenderManager(), cam, interaction.getBlocSelectionne());
        input.addMapping("Pause", new KeyTrigger(KeyInput.KEY_ESCAPE));
        input.addListener(this, "Pause");

        // 3. L'interface : viseur au centre, barre de blocs en bas
        Picture viseur = Ui.image("Viseur", "Interface/viseur.png", 33, 33);
        viseur.setLocalTranslation(Math.round(largeur / 2f - 16.5f), Math.round(hauteur / 2f - 16.5f), 0);
        interfaceJeu.attachChild(viseur);

        barre = new BarreBlocs(app.getAssetManager(), BlockInteraction.getInventaire(), largeur);
        interfaceJeu.attachChild(barre.getNoeud());
        app.getGuiNode().attachChild(interfaceJeu);

        construireMenuPause(largeur, hauteur);

        // 4. On arrive depuis le noir
        fondu = new Fondu(app.getAssetManager(), app.getGuiNode(), largeur, hauteur, 1f);
        fondu.vers(0f, 0.8f, null);

        Discord.afficher("Explore « " + sauvegarde.getNom() + " »", "Monde solo");
    }

    // ---------- Menu pause ----------

    private void construireMenuPause(float largeur, float hauteur) {
        // Un voile sombre sur le jeu
        Material mat = new Material(app.getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", new ColorRGBA(0.04f, 0.06f, 0.16f, 0.6f));
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        Geometry voile = new Geometry("Voile pause", new Quad(largeur, hauteur));
        voile.setMaterial(mat);
        voile.setLocalTranslation(0, 0, 10);
        menuPause.attachChild(voile);

        Label titre = Ui.titre("Pause");
        Ui.centrer(titre, largeur, hauteur * 0.70f);
        titre.move(0, 0, 10);
        menuPause.attachChild(titre);

        Label infos = Ui.petit(sauvegarde.getNom() + "   ·   Graine " + sauvegarde.getGraine());
        Ui.centrer(infos, largeur, hauteur * 0.70f - 56);
        infos.move(0, 0, 10);
        menuPause.attachChild(infos);

        Container boutons = new Container();
        boutons.setBackground(null);
        boutons.setInsets(new Insets3f(0, 0, 0, 0));
        boutons.addChild(Ui.bouton("Reprendre", 420, () -> setPause(false)));
        boutons.addChild(Ui.bouton("Sauvegarder et quitter", 420, this::quitterVersMenu));
        Ui.centrer(boutons, largeur, hauteur * 0.70f - 110);
        boutons.move(0, 0, 10);
        menuPause.attachChild(boutons);
    }

    private void setPause(boolean pause) {
        enPause = pause;
        joueur.setActif(!pause);
        interaction.setActif(!pause);
        input.setCursorVisible(pause);
        GuiGlobals.getInstance().setCursorEventsEnabled(pause);
        if (pause) {
            app.getGuiNode().attachChild(menuPause);
            sauvegarder(); // mettre en pause = un bon moment pour sauvegarder
        } else {
            menuPause.removeFromParent();
        }
    }

    private void quitterVersMenu() {
        if (enTrainDeQuitter) return;
        enTrainDeQuitter = true;
        fondu.vers(1f, 0.4f, () -> {
            getStateManager().detach(this); // cleanup() sauvegarde et range tout
            getStateManager().attach(new PanoramaState());
            getStateManager().attach(new MenuState());
        });
    }

    // ---------- Boucle de jeu ----------

    @Override
    public void update(float tpf) {
        fondu.update(tpf);
        ciel.suivre(cam);
        nuages.update(tpf, cam.getLocation());
        if (enPause) return; // le monde reste figé pendant la pause

        joueur.update(tpf);
        if (interaction.prendreGestePose()) main.geste();
        main.update(tpf, interaction.getBlocSelectionne(), interaction.isEnTrainDeFrapper(),
                joueur.getPosition(), joueur.isAuSol());
        interaction.update(tpf, main.getPositionMonde());
        if (interaction.prendreAbsorbes() > 0) main.absorber();
        rendu.mettreAJour();
        barre.update(tpf, interaction.getSelection(), interaction.getBlocSelectionne());

        tempsDepuisSauvegarde += tpf;
        if (tempsDepuisSauvegarde >= INTERVALLE_AUTO) {
            sauvegarder();
            tempsDepuisSauvegarde = 0;
        }
    }

    @Override
    public void onAction(String nom, boolean appuye, float tpf) {
        if (nom.equals("Pause") && appuye && !enTrainDeQuitter) {
            setPause(!enPause);
        }
    }

    private void sauvegarder() {
        try {
            sauvegarde.enregistrer(monde, joueur);
        } catch (IOException e) {
            System.err.println("Erreur pendant la sauvegarde : " + e.getMessage());
        }
    }

    /** Appelée quand on quitte le jeu : retour au menu OU fermeture de la fenêtre. */
    @Override
    protected void cleanup(Application application) {
        sauvegarder();
        interaction.detacher(input);
        main.detacher();
        input.deleteMapping("Pause");
        input.removeListener(this);
        scene.removeFromParent();
        interfaceJeu.removeFromParent();
        menuPause.removeFromParent();
        fondu.retirer();
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}