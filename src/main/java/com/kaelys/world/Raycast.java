package com.kaelys.world;

import com.jme3.math.Vector3f;

/** Trouve le premier bloc solide dans la direction du regard. */
public class Raycast {

    /**
     * Le résultat : le bloc touché (x, y, z), et la face touchée (nx, ny, nz).
     * Le bloc à poser va en (x + nx, y + ny, z + nz), contre la face touchée.
     */
    public record Visee(int x, int y, int z, int nx, int ny, int nz) {}

    public static Visee lancer(World monde, Vector3f origine, Vector3f direction, float portee) {
        // On avance de case en case le long du rayon (algorithme "DDA")
        int x = (int) Math.floor(origine.x);
        int y = (int) Math.floor(origine.y);
        int z = (int) Math.floor(origine.z);

        int pasX = direction.x > 0 ? 1 : -1;
        int pasY = direction.y > 0 ? 1 : -1;
        int pasZ = direction.z > 0 ? 1 : -1;

        // Distance à parcourir sur le rayon pour traverser une case entière, sur chaque axe
        float deltaX = direction.x == 0 ? Float.MAX_VALUE : Math.abs(1 / direction.x);
        float deltaY = direction.y == 0 ? Float.MAX_VALUE : Math.abs(1 / direction.y);
        float deltaZ = direction.z == 0 ? Float.MAX_VALUE : Math.abs(1 / direction.z);

        // Distance jusqu'à la prochaine "frontière" de case, sur chaque axe
        float maxX = direction.x == 0 ? Float.MAX_VALUE
                : (direction.x > 0 ? (x + 1 - origine.x) : (origine.x - x)) * deltaX;
        float maxY = direction.y == 0 ? Float.MAX_VALUE
                : (direction.y > 0 ? (y + 1 - origine.y) : (origine.y - y)) * deltaY;
        float maxZ = direction.z == 0 ? Float.MAX_VALUE
                : (direction.z > 0 ? (z + 1 - origine.z) : (origine.z - z)) * deltaZ;

        int nx = 0, ny = 0, nz = 0;
        float distance = 0;

        while (distance <= portee) {
            if (y >= 0 && monde.getBloc(x, y, z).isSolide()) {
                return new Visee(x, y, z, nx, ny, nz);
            }
            // On passe à la case suivante par l'axe dont la frontière est la plus proche
            if (maxX < maxY && maxX < maxZ) {
                x += pasX; distance = maxX; maxX += deltaX;
                nx = -pasX; ny = 0; nz = 0;
            } else if (maxY < maxZ) {
                y += pasY; distance = maxY; maxY += deltaY;
                nx = 0; ny = -pasY; nz = 0;
            } else {
                z += pasZ; distance = maxZ; maxZ += deltaZ;
                nx = 0; ny = 0; nz = -pasZ;
            }
        }
        return null; // rien de touché assez près
    }
}