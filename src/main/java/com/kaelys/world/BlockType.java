package com.kaelys.world;

import com.jme3.math.ColorRGBA;

public enum BlockType {
    //     nom affiché, couleur, dureté (secondes pour le casser)
    AIR("Air", null, 0f),
    HERBE("Herbe", new ColorRGBA(0.38f, 0.83f, 0.35f, 1f), 0.45f),
    TERRE("Terre", new ColorRGBA(0.55f, 0.37f, 0.24f, 1f), 0.40f),
    PIERRE("Pierre", new ColorRGBA(0.50f, 0.50f, 0.55f, 1f), 1.10f),
    SABLE("Sable", new ColorRGBA(0.93f, 0.86f, 0.60f, 1f), 0.30f),
    NEIGE("Neige", new ColorRGBA(0.95f, 0.97f, 1.00f, 1f), 0.25f);

    private final String nom;
    private final ColorRGBA couleur;
    private final float durete;

    BlockType(String nom, ColorRGBA couleur, float durete) {
        this.nom = nom;
        this.couleur = couleur;
        this.durete = durete;
    }

    /** Le nom affiché au joueur ("Herbe"), différent du nom Java (HERBE). */
    public String getNom() {
        return nom;
    }

    public ColorRGBA getCouleur() {
        return couleur;
    }

    /** Le temps (en secondes) qu'il faut maintenir le clic pour casser ce bloc. */
    public float getDurete() {
        return durete;
    }

    public boolean isSolide() {
        return this != AIR;
    }
}