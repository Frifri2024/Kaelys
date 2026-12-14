package com.kaelys.world;

import com.jme3.math.ColorRGBA;

public enum BlockType {
    AIR(null),
    HERBE(new ColorRGBA(0.38f, 0.83f, 0.35f, 1f)),
    TERRE(new ColorRGBA(0.55f, 0.37f, 0.24f, 1f)),
    PIERRE(new ColorRGBA(0.50f, 0.50f, 0.55f, 1f)),
    SABLE(new ColorRGBA(0.93f, 0.86f, 0.60f, 1f)),
    NEIGE(new ColorRGBA(0.95f, 0.97f, 1.00f, 1f));

    private final ColorRGBA couleur;

    BlockType(ColorRGBA couleur) {
        this.couleur = couleur;
    }

    public ColorRGBA getCouleur() {
        return couleur;
    }

    public boolean isSolide() {
        return this != AIR;
    }
}