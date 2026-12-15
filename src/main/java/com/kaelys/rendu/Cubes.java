package com.kaelys.rendu;

import com.jme3.math.ColorRGBA;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;

/** Fabrique des petits pavés colorés (la main, le bloc tenu, les éclats). */
public final class Cubes {

    // La lumière de chaque face, comme pour les blocs du monde : dessus clair, dessous sombre
    private static final float DESSUS = 1.0f, DESSOUS = 0.5f, COTE_X = 0.8f, COTE_Z = 0.65f;

    private Cubes() {
    }

    /** Un cube centré sur (0, 0, 0). */
    public static Mesh cube(float taille, ColorRGBA couleur) {
        return pave(taille, taille, taille, couleur);
    }

    /** Un pavé centré sur (0, 0, 0), de taille lx * ly * lz. */
    public static Mesh pave(float lx, float ly, float lz, ColorRGBA c) {
        float a = lx / 2, b = ly / 2, d = lz / 2;
        // 6 faces de 4 coins, dans le sens inverse des aiguilles d'une montre vu de dehors
        float[][] faces = {
                {-a, b, -d,  -a, b, d,   a, b, d,    a, b, -d},   // dessus
                {-a, -b, -d,  a, -b, -d,  a, -b, d,  -a, -b, d},  // dessous
                {a, -b, -d,   a, b, -d,   a, b, d,    a, -b, d},  // +X
                {-a, -b, -d, -a, -b, d,  -a, b, d,   -a, b, -d},  // -X
                {-a, -b, d,   a, -b, d,   a, b, d,   -a, b, d},   // +Z
                {-a, -b, -d, -a, b, -d,   a, b, -d,   a, -b, -d}  // -Z
        };
        float[] lumieres = {DESSUS, DESSOUS, COTE_X, COTE_X, COTE_Z, COTE_Z};

        float[] positions = new float[6 * 4 * 3];
        float[] couleurs = new float[6 * 4 * 4];
        int[] index = new int[6 * 6];
        for (int f = 0; f < 6; f++) {
            System.arraycopy(faces[f], 0, positions, f * 12, 12);
            for (int s = 0; s < 4; s++) {
                int k = (f * 4 + s) * 4;
                couleurs[k] = c.r * lumieres[f];
                couleurs[k + 1] = c.g * lumieres[f];
                couleurs[k + 2] = c.b * lumieres[f];
                couleurs[k + 3] = c.a;
            }
            int debut = f * 4;
            int[] tri = {debut, debut + 1, debut + 2, debut, debut + 2, debut + 3};
            System.arraycopy(tri, 0, index, f * 6, 6);
        }

        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, positions);
        mesh.setBuffer(VertexBuffer.Type.Color, 4, couleurs);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, index);
        mesh.updateBound();
        return mesh;
    }
}