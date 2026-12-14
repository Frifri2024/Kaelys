package com.kaelys.world;

import com.jme3.math.ColorRGBA;

public enum BlockType {
    AIR("Air", null),
    HERBE("Herbe", new ColorRGBA(0.38f, 0.83f, 0.35f, 1f)),
    TERRE("Terre", new ColorRGBA(0.55f, 0.37f, 0.24f, 1f)),
    PIERRE("Pierre", new ColorRGBA(0.50f, 0.50f, 0.55f, 1f)),
    SABLE("Sable", new ColorRGBA(0.93f, 0.86f, 0.60f, 1f)),
    NEIGE("Neige", new ColorRGBA(0.95f, 0.97f, 1.00f, 1f));

    private final String nom;
    private final ColorRGBA couleur;

    BlockType(String nom, ColorRGBA couleur) {
        this.nom = nom;
        this.couleur = couleur;
    }

    /** Le nom affiché au joueur ("Herbe"), différent du nom Java (HERBE). */
    public String getNom() {
        return nom;
    }

    public ColorRGBA getCouleur() {
        return couleur;
    }

    public boolean isSolide() {
        return this != AIR;
    }
}