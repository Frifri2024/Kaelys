package com.kaelys.player;

import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.debug.WireBox;
import com.kaelys.rendu.Cubes;
import com.kaelys.world.BlockType;
import com.kaelys.world.Raycast;
import com.kaelys.world.World;

import java.util.Random;

/**
 * Casser (maintenir le clic gauche) et poser (clic droit) des blocs.
 * Pendant qu'on casse, le bloc s'illumine et tremble, puis il éclate
 * et ses morceaux sont aspirés dans la main.
 */
public class BlockInteraction implements ActionListener {

    private static final float PORTEE = 6f;              // en blocs
    private static final float PAUSE_ENTRE_BLOCS = 0.15f; // petite pause avant d'attaquer le bloc suivant
    private static final ColorRGBA LUEUR = new ColorRGBA(1.00f, 0.93f, 0.72f, 1f);
    private static final ColorRGBA DORE = new ColorRGBA(1.00f, 0.80f, 0.40f, 1f);

    // Les blocs qu'on peut poser, choisis avec les touches 1 à 5
    private static final BlockType[] INVENTAIRE = {
            BlockType.HERBE, BlockType.TERRE, BlockType.PIERRE, BlockType.SABLE, BlockType.NEIGE
    };

    private final World monde;
    private final PlayerController joueur;
    private final Camera cam;
    private final Geometry contour;   // le cadre autour du bloc visé
    private final Material matContour;
    private final Geometry lueur;     // la lumière qui monte sur le bloc qu'on casse
    private final Material matLueur;
    private final Eclats eclats;
    private final AudioNode sonCasse;
    private final AudioNode sonPose;
    private final AudioNode sonCoup;
    private final Random hasard = new Random();

    private Raycast.Visee visee;
    private int selection = 0;
    private boolean actif = true;     // false pendant la pause

    // Le cassage en cours
    private boolean casserEnfonce = false;
    private int cibleX, cibleY, cibleZ;
    private boolean cibleValide = false;
    private float progression = 0;    // de 0 à 1
    private float attente = 0;
    private float tempsMiettes = 0;
    private boolean vientDePoser = false;

    public BlockInteraction(World monde, PlayerController joueur, Camera cam,
                            InputManager input, AssetManager assetManager, Node rootNode) {
        this.monde = monde;
        this.joueur = joueur;
        this.cam = cam;

        input.addMapping("Casser", new MouseButtonTrigger(MouseInput.BUTTON_LEFT));
        input.addMapping("Poser", new MouseButtonTrigger(MouseInput.BUTTON_RIGHT));
        input.addListener(this, "Casser", "Poser");

        // Touches 1 à 5 (la rangée du haut : & é " ' ( sur AZERTY)
        int[] touches = {KeyInput.KEY_1, KeyInput.KEY_2, KeyInput.KEY_3, KeyInput.KEY_4, KeyInput.KEY_5};
        for (int i = 0; i < touches.length; i++) {
            input.addMapping("Slot" + i, new KeyTrigger(touches[i]));
            input.addListener(this, "Slot" + i);
        }

        // La molette de la souris fait défiler les blocs
        input.addMapping("SlotSuivant", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, true));
        input.addMapping("SlotPrecedent", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, false));
        input.addListener(this, "SlotSuivant", "SlotPrecedent");

        contour = new Geometry("Contour", new WireBox(0.505f, 0.505f, 0.505f));
        matContour = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        matContour.setColor("Color", ColorRGBA.Black);
        contour.setMaterial(matContour);
        rootNode.attachChild(contour);

        // Un cube lumineux et transparent, un poil plus grand que le bloc
        lueur = new Geometry("Lueur", Cubes.cube(1.02f, ColorRGBA.White));
        matLueur = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        matLueur.setBoolean("VertexColor", true);
        matLueur.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        matLueur.getAdditionalRenderState().setDepthWrite(false);
        lueur.setMaterial(matLueur);
        lueur.setQueueBucket(RenderQueue.Bucket.Transparent);
        lueur.setCullHint(Spatial.CullHint.Always);
        rootNode.attachChild(lueur);

        eclats = new Eclats(assetManager, rootNode);

        sonCasse = son(assetManager, "Sons/casse.wav", 0.8f);
        sonPose = son(assetManager, "Sons/pose.wav", 0.7f);
        sonCoup = son(assetManager, "Sons/coup.wav", 0.35f);
    }

    private static AudioNode son(AssetManager assets, String chemin, float volume) {
        AudioNode son = new AudioNode(assets, chemin, AudioData.DataType.Buffer);
        son.setPositional(false);
        son.setVolume(volume);
        return son;
    }

    /** Retire les touches et les objets 3D (quand on revient au menu). */
    public void detacher(InputManager input) {
        input.deleteMapping("Casser");
        input.deleteMapping("Poser");
        input.deleteMapping("SlotSuivant");
        input.deleteMapping("SlotPrecedent");
        for (int i = 0; i < INVENTAIRE.length; i++) {
            input.deleteMapping("Slot" + i);
        }
        input.removeListener(this);
        contour.removeFromParent();
        lueur.removeFromParent();
        eclats.detacher();
    }

    /** À chaque image. "main" = la position de la main dans le monde (pour aspirer les éclats). */
    public void update(float tpf, Vector3f main) {
        eclats.update(tpf, main);
        if (!actif) return;

        // 1. Le bloc visé et son contour
        visee = Raycast.lancer(monde, cam.getLocation(), cam.getDirection(), PORTEE);
        if (visee != null) {
            contour.setLocalTranslation(visee.x() + 0.5f, visee.y() + 0.5f, visee.z() + 0.5f);
            contour.setCullHint(Spatial.CullHint.Inherit);
        } else {
            contour.setCullHint(Spatial.CullHint.Always);
        }

        // 2. Le cassage
        attente = Math.max(0, attente - tpf);
        if (casserEnfonce && visee != null && attente <= 0) {
            // On vise un autre bloc ? On recommence à zéro
            if (!cibleValide || visee.x() != cibleX || visee.y() != cibleY || visee.z() != cibleZ) {
                cibleX = visee.x();
                cibleY = visee.y();
                cibleZ = visee.z();
                cibleValide = true;
                progression = 0;
                tempsMiettes = 0;
            }
            BlockType type = monde.getBloc(cibleX, cibleY, cibleZ);
            progression += tpf / Math.max(0.05f, type.getDurete());

            // Des miettes sautent de la face qu'on frappe, au rythme des coups de main
            tempsMiettes -= tpf;
            if (tempsMiettes <= 0) {
                Vector3f normale = new Vector3f(visee.nx(), visee.ny(), visee.nz());
                Vector3f point = new Vector3f(cibleX + 0.5f, cibleY + 0.5f, cibleZ + 0.5f).addLocal(normale.mult(0.52f));
                eclats.miettes(point, normale, type.getCouleur(), 3);
                sonCoup.setPitch(0.9f + hasard.nextFloat() * 0.25f);
                sonCoup.playInstance();
                tempsMiettes = 0.28f; // la même durée qu'un coup de main
            }

            if (progression >= 1) {
                monde.setBloc(cibleX, cibleY, cibleZ, BlockType.AIR);
                eclats.eclater(cibleX, cibleY, cibleZ, type.getCouleur());
                sonCasse.setPitch(0.9f + hasard.nextFloat() * 0.2f);
                sonCasse.playInstance();
                cibleValide = false;
                progression = 0;
                attente = PAUSE_ENTRE_BLOCS;
            }
        } else if (!casserEnfonce || visee == null) {
            cibleValide = false;
            progression = 0;
        }

        afficherProgression();
    }

    /** Le bloc s'illumine de plus en plus et tremble, le contour devient doré. */
    private void afficherProgression() {
        if (!cibleValide || progression <= 0) {
            lueur.setCullHint(Spatial.CullHint.Always);
            matContour.setColor("Color", ColorRGBA.Black);
            return;
        }
        float p = progression;
        float tremblement = 0.025f * p;
        lueur.setLocalTranslation(
                cibleX + 0.5f + (hasard.nextFloat() - 0.5f) * tremblement,
                cibleY + 0.5f + (hasard.nextFloat() - 0.5f) * tremblement,
                cibleZ + 0.5f + (hasard.nextFloat() - 0.5f) * tremblement);
        lueur.setLocalScale(1f + 0.04f * p * p);
        ColorRGBA c = LUEUR.clone();
        c.a = 0.08f + 0.55f * p * p + 0.06f * FastMath.sin(p * 40f);
        matLueur.setColor("Color", c);
        lueur.setCullHint(Spatial.CullHint.Inherit);
        matContour.setColor("Color", ColorRGBA.Black.clone().interpolateLocal(DORE, p));
    }

    @Override
    public void onAction(String nom, boolean appuye, float tpf) {
        if (!actif) return;

        if (nom.equals("Casser")) {
            casserEnfonce = appuye; // on casse tant que le bouton est enfoncé
            return;
        }
        if (!appuye) return; // pour le reste, on agit seulement quand on appuie

        if (nom.equals("SlotSuivant")) {
            selection = (selection + 1) % INVENTAIRE.length;
            return;
        }
        if (nom.equals("SlotPrecedent")) {
            selection = (selection + INVENTAIRE.length - 1) % INVENTAIRE.length;
            return;
        }
        if (nom.startsWith("Slot")) {
            selection = Integer.parseInt(nom.substring(4));
            return;
        }
        if (nom.equals("Poser") && visee != null) {
            int x = visee.x() + visee.nx();
            int y = visee.y() + visee.ny();
            int z = visee.z() + visee.nz();
            // On ne pose pas un bloc sur soi-même, ni là où il y a déjà un bloc
            if (!joueur.occupe(x, y, z) && !monde.getBloc(x, y, z).isSolide()) {
                monde.setBloc(x, y, z, getBlocSelectionne());
                sonPose.setPitch(0.9f + hasard.nextFloat() * 0.2f);
                sonPose.playInstance();
                vientDePoser = true;
            }
        }
    }

    /** Est-ce que le joueur est en train de taper (clic gauche maintenu) ? */
    public boolean isEnTrainDeFrapper() {
        return actif && casserEnfonce;
    }

    /** true une seule fois après chaque bloc posé (pour animer la main). */
    public boolean prendreGestePose() {
        boolean b = vientDePoser;
        vientDePoser = false;
        return b;
    }

    /** Combien d'éclats sont arrivés dans la main depuis la dernière fois. */
    public int prendreAbsorbes() {
        return eclats.prendreAbsorbes();
    }

    public BlockType getBlocSelectionne() {
        return INVENTAIRE[selection];
    }

    public int getSelection() {
        return selection;
    }

    public static BlockType[] getInventaire() {
        return INVENTAIRE.clone();
    }

    public void setActif(boolean actif) {
        this.actif = actif;
        casserEnfonce = false;
        cibleValide = false;
        progression = 0;
        afficherProgression();
        contour.setCullHint(actif ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }
}