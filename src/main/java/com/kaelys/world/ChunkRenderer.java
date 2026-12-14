package com.kaelys.world;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;

import java.util.HashMap;
import java.util.Map;

/** S'occupe d'afficher les chunks, et de redessiner ceux qui ont changé. */
public class ChunkRenderer {

    private final World monde;
    private final Node noeud = new Node("Monde");
    private final Material materiau;
    private final Map<Chunk, Geometry> geometries = new HashMap<>();

    public ChunkRenderer(World monde, Node parent, AssetManager assetManager) {
        this.monde = monde;
        materiau = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        materiau.setBoolean("VertexColor", true);
        parent.attachChild(noeud);
    }

    public void afficherTout() {
        for (Chunk chunk : monde.getChunks()) {
            reconstruire(chunk);
        }
    }

    /** À appeler à chaque image : redessine seulement les chunks modifiés. */
    public void mettreAJour() {
        for (Chunk chunk : monde.prendreChunksAReconstruire()) {
            reconstruire(chunk);
        }
    }

    private void reconstruire(Chunk chunk) {
        Geometry geo = geometries.get(chunk);
        if (geo == null) {
            geo = new Geometry("Chunk " + chunk.getCx() + "," + chunk.getCz());
            geo.setMaterial(materiau);
            geo.setLocalTranslation(chunk.getCx() * Chunk.LARGEUR, 0, chunk.getCz() * Chunk.LARGEUR);
            noeud.attachChild(geo);
            geometries.put(chunk, geo);
        }
        geo.setMesh(ChunkMesher.construire(monde, chunk));
    }
}