package com.kaelys.world;

public class TerrainGenerator {

    private static final int NIVEAU_PLAGE = 18; // en dessous : sable
    private static final int NIVEAU_NEIGE = 36; // au dessus : neige

    private final PerlinNoise bruit;

    public TerrainGenerator(long graine) {
        this.bruit = new PerlinNoise(graine);
    }

    /** Hauteur du sol à une position du monde (en blocs). */
    public int hauteur(int wx, int wz) {
        double h = 0;
        double amplitude = 1;
        double frequence = 1.0 / 64;
        double total = 0;

        // 4 "octaves" : grandes collines + petits détails par-dessus
        for (int o = 0; o < 4; o++) {
            h += bruit.bruit(wx * frequence, wz * frequence) * amplitude;
            total += amplitude;
            amplitude *= 0.5;
            frequence *= 2;
        }
        h /= total; // h est entre -1 et 1 environ

        return (int) (26 + h * 40);
    }

    public void remplir(Chunk chunk) {
        for (int x = 0; x < Chunk.LARGEUR; x++) {
            for (int z = 0; z < Chunk.LARGEUR; z++) {
                int wx = chunk.getCx() * Chunk.LARGEUR + x;
                int wz = chunk.getCz() * Chunk.LARGEUR + z;
                int h = Math.max(1, Math.min(hauteur(wx, wz), Chunk.HAUTEUR));

                for (int y = 0; y < h; y++) {
                    BlockType type;
                    if (y == h - 1) {
                        if (h <= NIVEAU_PLAGE)      type = BlockType.SABLE;
                        else if (h >= NIVEAU_NEIGE) type = BlockType.NEIGE;
                        else                        type = BlockType.HERBE;
                    } else if (y >= h - 4) {
                        type = (h <= NIVEAU_PLAGE) ? BlockType.SABLE : BlockType.TERRE;
                    } else {
                        type = BlockType.PIERRE;
                    }
                    chunk.set(x, y, z, type);
                }
            }
        }
    }
}