package com.kaelys.rendu;

import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Des nuages en blocs qui dérivent lentement dans le ciel. */
public class Nuages {

    private static final float ALTITUDE = 74f;
    private static final float ZONE = 640f;     // les nuages sont répartis sur un carré de cette taille
    private static final float VITESSE = 1.2f;  // blocs par seconde
    private static final int CELLULE = 4;        // un "pixel" de nuage = 4 x 4 blocs
    private static final int EPAISSEUR = 3;

    private final Node noeud = new Node("Nuages");
    private final List<Geometry> amas = new ArrayList<>();

    public Nuages(Material materiau, long graine) {
        Random hasard = new Random(graine);
        for (int i = 0; i < 45; i++) {
            Geometry nuage = new Geometry("Nuage " + i, construireAmas(hasard));
            nuage.setMaterial(materiau);
            nuage.setQueueBucket(RenderQueue.Bucket.Transparent);
            nuage.setLocalTranslation(
                    (hasard.nextFloat() - 0.5f) * ZONE,
                    ALTITUDE + hasard.nextInt(6),
                    (hasard.nextFloat() - 0.5f) * ZONE);
            noeud.attachChild(nuage);
            amas.add(nuage);
        }
    }

    public Node getNoeud() {
        return noeud;
    }

    /** Fait avancer les nuages, et ramène de l'autre côté ceux qui sont trop loin du centre. */
    public void update(float tpf, Vector3f centre) {
        for (Geometry nuage : amas) {
            Vector3f p = nuage.getLocalTranslation().clone();
            p.x += VITESSE * tpf;
            if (p.x - centre.x > ZONE / 2) p.x -= ZONE;
            if (p.x - centre.x < -ZONE / 2) p.x += ZONE;
            if (p.z - centre.z > ZONE / 2) p.z -= ZONE;
            if (p.z - centre.z < -ZONE / 2) p.z += ZONE;
            nuage.setLocalTranslation(p);
        }
    }

    /** Un amas : une forme ronde et irrégulière sur une petite grille, transformée en blocs. */
    private static Mesh construireAmas(Random hasard) {
        int largeur = 4 + hasard.nextInt(8);
        int profondeur = 3 + hasard.nextInt(6);
        boolean[][] plein = new boolean[largeur][profondeur];

        // 2 ou 3 ellipses qui se chevauchent = une forme de nuage
        int ellipses = 2 + hasard.nextInt(2);
        for (int e = 0; e < ellipses; e++) {
            float cx = hasard.nextFloat() * largeur, cz = hasard.nextFloat() * profondeur;
            float rx = 1.5f + hasard.nextFloat() * largeur / 2f, rz = 1.2f + hasard.nextFloat() * profondeur / 2f;
            for (int x = 0; x < largeur; x++)
                for (int z = 0; z < profondeur; z++) {
                    float dx = (x + 0.5f - cx) / rx, dz = (z + 0.5f - cz) / rz;
                    if (dx * dx + dz * dz <= 1f) plein[x][z] = true;
                }
        }

        List<Float> pos = new ArrayList<>();
        List<Float> col = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        float h = EPAISSEUR;
        for (int x = 0; x < largeur; x++) {
            for (int z = 0; z < profondeur; z++) {
                if (!plein[x][z]) continue;
                float x0 = x * CELLULE, x1 = x0 + CELLULE, z0 = z * CELLULE, z1 = z0 + CELLULE;
                // dessus, dessous
                face(pos, col, idx, new float[] {x0, h, z0, x0, h, z1, x1, h, z1, x1, h, z0}, 1.00f);
                face(pos, col, idx, new float[] {x0, 0, z0, x1, 0, z0, x1, 0, z1, x0, 0, z1}, 0.80f);
                // les côtés, seulement s'il n'y a pas de nuage à côté
                if (x + 1 >= largeur || !plein[x + 1][z])
                    face(pos, col, idx, new float[] {x1, 0, z0, x1, h, z0, x1, h, z1, x1, 0, z1}, 0.92f);
                if (x - 1 < 0 || !plein[x - 1][z])
                    face(pos, col, idx, new float[] {x0, 0, z0, x0, 0, z1, x0, h, z1, x0, h, z0}, 0.92f);
                if (z + 1 >= profondeur || !plein[x][z + 1])
                    face(pos, col, idx, new float[] {x0, 0, z1, x1, 0, z1, x1, h, z1, x0, h, z1}, 0.88f);
                if (z - 1 < 0 || !plein[x][z - 1])
                    face(pos, col, idx, new float[] {x0, 0, z0, x0, h, z0, x1, h, z0, x1, 0, z0}, 0.88f);
            }
        }

        Mesh mesh = new Mesh();
        float[] p = new float[pos.size()];
        for (int i = 0; i < p.length; i++) p[i] = pos.get(i);
        float[] c = new float[col.size()];
        for (int i = 0; i < c.length; i++) c[i] = col.get(i);
        int[] t = new int[idx.size()];
        for (int i = 0; i < t.length; i++) t[i] = idx.get(i);
        mesh.setBuffer(VertexBuffer.Type.Position, 3, p);
        mesh.setBuffer(VertexBuffer.Type.Color, 4, c);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, t);
        mesh.updateBound();
        return mesh;
    }

    private static void face(List<Float> pos, List<Float> col, List<Integer> idx, float[] coins, float lumiere) {
        int debut = pos.size() / 3;
        for (int i = 0; i < 12; i++) pos.add(coins[i]);
        for (int i = 0; i < 4; i++) {
            col.add(lumiere); col.add(lumiere); col.add(Math.min(1f, lumiere + 0.04f)); col.add(0.88f);
        }
        idx.add(debut); idx.add(debut + 1); idx.add(debut + 2);
        idx.add(debut); idx.add(debut + 2); idx.add(debut + 3);
    }
}