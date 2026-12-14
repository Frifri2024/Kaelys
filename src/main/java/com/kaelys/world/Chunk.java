package com.kaelys.world;

public class Chunk {

    public static final int LARGEUR = 16;  // taille en X et en Z
    public static final int HAUTEUR = 64;  // taille en Y

    private final int cx; // position du chunk dans la grille (pas en blocs !)
    private final int cz;
    private final BlockType[][][] blocs = new BlockType[LARGEUR][HAUTEUR][LARGEUR];

    public Chunk(int cx, int cz) {
        this.cx = cx;
        this.cz = cz;
        for (int x = 0; x < LARGEUR; x++)
            for (int y = 0; y < HAUTEUR; y++)
                for (int z = 0; z < LARGEUR; z++)
                    blocs[x][y][z] = BlockType.AIR;
    }

    public int getCx() { return cx; }
    public int getCz() { return cz; }

    private boolean dansLeChunk(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < LARGEUR && y < HAUTEUR && z < LARGEUR;
    }

    public BlockType get(int x, int y, int z) {
        if (!dansLeChunk(x, y, z)) return BlockType.AIR;
        return blocs[x][y][z];
    }

    public void set(int x, int y, int z, BlockType type) {
        if (dansLeChunk(x, y, z)) blocs[x][y][z] = type;
    }
}