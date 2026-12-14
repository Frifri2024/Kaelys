package com.kaelys.player;

import com.jme3.asset.AssetManager;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.debug.WireBox;
import com.kaelys.world.BlockType;
import com.kaelys.world.Raycast;
import com.kaelys.world.World;

/** Casser (clic gauche) et poser (clic droit) des blocs. */
public class BlockInteraction implements ActionListener {

    private static final float PORTEE = 6f; // en blocs

    // Les blocs qu'on peut poser, choisis avec les touches 1 à 5
    private static final BlockType[] INVENTAIRE = {
            BlockType.HERBE, BlockType.TERRE, BlockType.PIERRE, BlockType.SABLE, BlockType.NEIGE
    };

    private final World monde;
    private final PlayerController joueur;
    private final Camera cam;
    private final Geometry contour; // le cadre noir autour du bloc visé

    private Raycast.Visee visee;
    private int selection = 0;
    private boolean actif = true; // false pendant la pause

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
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", ColorRGBA.Black);
        contour.setMaterial(mat);
        rootNode.attachChild(contour);
    }

    /** Retire les touches et le contour (quand on revient au menu). */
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
    }

    /** À appeler à chaque image : cherche le bloc visé et place le contour dessus. */
    public void update() {
        if (!actif) return;
        visee = Raycast.lancer(monde, cam.getLocation(), cam.getDirection(), PORTEE);
        if (visee != null) {
            contour.setLocalTranslation(visee.x() + 0.5f, visee.y() + 0.5f, visee.z() + 0.5f);
            contour.setCullHint(Spatial.CullHint.Inherit);  // visible
        } else {
            contour.setCullHint(Spatial.CullHint.Always);   // caché
        }
    }

    @Override
    public void onAction(String nom, boolean appuye, float tpf) {
        if (!appuye || !actif) return; // on agit seulement quand on appuie, pas quand on relâche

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
        if (visee == null) return;

        if (nom.equals("Casser")) {
            monde.setBloc(visee.x(), visee.y(), visee.z(), BlockType.AIR);
        } else if (nom.equals("Poser")) {
            int x = visee.x() + visee.nx();
            int y = visee.y() + visee.ny();
            int z = visee.z() + visee.nz();
            // On ne pose pas un bloc sur soi-même, ni là où il y a déjà un bloc
            if (!joueur.occupe(x, y, z) && !monde.getBloc(x, y, z).isSolide()) {
                monde.setBloc(x, y, z, getBlocSelectionne());
            }
        }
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
        contour.setCullHint(actif ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }
}