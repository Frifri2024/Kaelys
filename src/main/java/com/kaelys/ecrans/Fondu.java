package com.kaelys.ecrans;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;

/** Un voile noir plein écran, pour des transitions en douceur entre les écrans. */
public class Fondu {

    private final Geometry voile;
    private final Material materiau;
    private float opacite;
    private float cible;
    private float vitesse;
    private Runnable quandFini;

    public Fondu(AssetManager assets, Node guiNode, float largeur, float hauteur, float opaciteDepart) {
        materiau = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        materiau.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        voile = new Geometry("Fondu", new Quad(largeur, hauteur));
        voile.setMaterial(materiau);
        voile.setLocalTranslation(0, 0, 50); // devant tout le reste de l'interface
        guiNode.attachChild(voile);
        opacite = cible = opaciteDepart;
        appliquer();
    }

    /** Va vers le noir (1) ou vers la transparence (0) en "duree" secondes, puis lance "quandFini". */
    public void vers(float cible, float duree, Runnable quandFini) {
        this.cible = cible;
        this.vitesse = Math.abs(cible - opacite) / Math.max(duree, 0.001f);
        this.quandFini = quandFini;
    }

    public void update(float tpf) {
        if (opacite == cible) return;
        if (opacite < cible) opacite = Math.min(cible, opacite + vitesse * tpf);
        else                 opacite = Math.max(cible, opacite - vitesse * tpf);
        appliquer();
        if (opacite == cible && quandFini != null) {
            Runnable action = quandFini;
            quandFini = null;
            action.run();
        }
    }

    public void retirer() {
        voile.removeFromParent();
    }

    private void appliquer() {
        materiau.setColor("Color", new ColorRGBA(0.02f, 0.03f, 0.09f, opacite));
    }
}