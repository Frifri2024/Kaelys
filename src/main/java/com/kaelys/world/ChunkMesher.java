package com.kaelys.world;

import com.jme3.math.ColorRGBA;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;

import java.util.ArrayList;
import java.util.List;

public class ChunkMesher {

    // Les 6 directions : dessus, dessous, +X, -X, +Z, -Z
    private static final int[][] DIRECTIONS = {
            {0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}
    };

    // Les 4 coins de chaque face, dans l'ordre anti-horaire vu de l'extérieur
    private static final float[][][] FACES = {
            {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}}, // dessus
            {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}}, // dessous
            {{1, 0, 0}, {1, 1, 0}, {1, 1, 1}, {1, 0, 1}}, // +X
            {{0, 0, 0}, {0, 0, 1}, {0, 1, 1}, {0, 1, 0}}, // -X
            {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}}, // +Z
            {{0, 0, 0}, {0, 1, 0}, {1, 1, 0}, {1, 0, 0}}  // -Z
    };

    // Ombrage simple pour voir le relief : le dessus est le plus clair
    private static final float[] LUMIERE = {1.0f, 0.5f, 0.8f, 0.8f, 0.65f, 0.65f};

    public static Mesh construire(World monde, Chunk chunk) {
        int baseX = chunk.getCx() * Chunk.LARGEUR;
        int baseZ = chunk.getCz() * Chunk.LARGEUR;

        List<Float> positions = new ArrayList<>();
        List<Float> couleurs = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();

        for (int x = 0; x < Chunk.LARGEUR; x++) {
            for (int y = 0; y < Chunk.HAUTEUR; y++) {
                for (int z = 0; z < Chunk.LARGEUR; z++) {
                    BlockType type = chunk.get(x, y, z);
                    if (!type.isSolide()) continue;

                    for (int f = 0; f < 6; f++) {
                        int[] d = DIRECTIONS[f];
                        // On regarde le voisin dans le MONDE : il peut être dans le chunk d'à côté
                        BlockType voisin = monde.getBloc(baseX + x + d[0], y + d[1], baseZ + z + d[2]);
                        if (voisin.isSolide()) continue; // face cachée : on ne la dessine pas

                        int debut = positions.size() / 3;
                        ColorRGBA c = type.getCouleur();
                        for (float[] coin : FACES[f]) {
                            positions.add(x + coin[0]);
                            positions.add(y + coin[1]);
                            positions.add(z + coin[2]);
                            couleurs.add(c.r * LUMIERE[f]);
                            couleurs.add(c.g * LUMIERE[f]);
                            couleurs.add(c.b * LUMIERE[f]);
                            couleurs.add(1f);
                        }
                        // 2 triangles par face
                        indices.add(debut);     indices.add(debut + 1); indices.add(debut + 2);
                        indices.add(debut);     indices.add(debut + 2); indices.add(debut + 3);
                    }
                }
            }
        }

        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, versFloat(positions));
        mesh.setBuffer(VertexBuffer.Type.Color, 4, versFloat(couleurs));
        mesh.setBuffer(VertexBuffer.Type.Index, 3, versInt(indices));
        mesh.updateBound();
        return mesh;
    }

    private static float[] versFloat(List<Float> liste) {
        float[] t = new float[liste.size()];
        for (int i = 0; i < t.length; i++) t[i] = liste.get(i);
        return t;
    }

    private static int[] versInt(List<Integer> liste) {
        int[] t = new int[liste.size()];
        for (int i = 0; i < t.length; i++) t[i] = liste.get(i);
        return t;
    }
}