package com.kaelys.world;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class World {

    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final TerrainGenerator generateur;

    public World(long graine) {
        this.generateur = new TerrainGenerator(graine);
    }

    /** Transforme (cx, cz) en une seule clé pour la Map. */
    private static long cle(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    public Chunk getChunk(int cx, int cz) {
        return chunks.get(cle(cx, cz));
    }

    public Collection<Chunk> getChunks() {
        return chunks.values();
    }

    /** Génère tous les chunks dans un carré autour de (0, 0). */
    public void generer(int rayon) {
        for (int cx = -rayon; cx <= rayon; cx++) {
            for (int cz = -rayon; cz <= rayon; cz++) {
                Chunk chunk = new Chunk(cx, cz);
                generateur.remplir(chunk);
                chunks.put(cle(cx, cz), chunk);
            }
        }
    }

    /** Le bloc à une position du MONDE (pas du chunk). */
    public BlockType getBloc(int wx, int wy, int wz) {
        if (wy < 0) return BlockType.PIERRE; // sous le monde : plein, pour ne pas dessiner le dessous
        if (wy >= Chunk.HAUTEUR) return BlockType.AIR;

        Chunk chunk = getChunk(Math.floorDiv(wx, Chunk.LARGEUR), Math.floorDiv(wz, Chunk.LARGEUR));
        if (chunk == null) return BlockType.AIR;
        return chunk.get(Math.floorMod(wx, Chunk.LARGEUR), wy, Math.floorMod(wz, Chunk.LARGEUR));
    }

    /** Hauteur où on peut poser les pieds (au-dessus du bloc solide le plus haut). */
    public int hauteurSol(int wx, int wz) {
        for (int y = Chunk.HAUTEUR - 1; y >= 0; y--) {
            if (getBloc(wx, y, wz).isSolide()) return y + 1;
        }
        return 0;
    }
}