package com.kaelys.rendu;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;

/** Fabrique les matériaux "Voxel" (couleurs des blocs + brouillard). */
public final class MateriauVoxel {

    private MateriauVoxel() {
    }

    /** Pour le terrain : opaque. */
    public static Material opaque(AssetManager assets, ColorRGBA brouillard, float debut, float fin) {
        Material mat = new Material(assets, "Materials/Voxel.j3md");
        mat.setColor("FogColor", brouillard);
        mat.setFloat("FogStart", debut);
        mat.setFloat("FogEnd", fin);
        return mat;
    }

    /** Pour les nuages : légèrement transparent. */
    public static Material transparent(AssetManager assets, ColorRGBA brouillard, float debut, float fin) {
        Material mat = opaque(assets, brouillard, debut, fin);
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        mat.getAdditionalRenderState().setDepthWrite(false);
        return mat;
    }
}