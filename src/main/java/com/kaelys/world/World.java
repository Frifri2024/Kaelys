package com.kaelys.world;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class World {

    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final long graine;
    private final TerrainGenerator generateur;
    private final Map<Position, BlockType> modifications; // blocs cassés ou posés par le joueur
    private final Set<Chunk> aReconstruire = new HashSet<>(); // chunks modifiés à redessiner

    public World(long graine) {
        this(graine, Map.of());
    }

    /** Un monde avec des modifications déjà faites (chargées depuis une sauvegarde). */
    public World(long graine, Map<Position, BlockType> modifications) {
        this.graine = graine;
        this.generateur = new TerrainGenerator(graine);
        this.modifications = new HashMap<>(modifications);
    }

    public long getGraine() {
        return graine;
    }

    /** Tous les blocs modifiés par le joueur (en lecture seule). */
    public Map<Position, BlockType> getModifications() {
        return Collections.unmodifiableMap(modifications);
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

        // On remet les blocs que le joueur avait modifiés par-dessus le terrain généré
        for (Map.Entry<Position, BlockType> modif : modifications.entrySet()) {
            Position p = modif.getKey();
            Chunk chunk = getChunk(Math.floorDiv(p.x(), Chunk.LARGEUR), Math.floorDiv(p.z(), Chunk.LARGEUR));
            if (chunk != null) {
                chunk.set(Math.floorMod(p.x(), Chunk.LARGEUR), p.y(), Math.floorMod(p.z(), Chunk.LARGEUR), modif.getValue());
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

    /** Change un bloc du monde, et note les chunks qu'il faudra redessiner. */
    public void setBloc(int wx, int wy, int wz, BlockType type) {
        if (wy < 0 || wy >= Chunk.HAUTEUR) return;

        int cx = Math.floorDiv(wx, Chunk.LARGEUR);
        int cz = Math.floorDiv(wz, Chunk.LARGEUR);
        Chunk chunk = getChunk(cx, cz);
        if (chunk == null) return;

        int lx = Math.floorMod(wx, Chunk.LARGEUR);
        int lz = Math.floorMod(wz, Chunk.LARGEUR);
        chunk.set(lx, wy, lz, type);
        modifications.put(new Position(wx, wy, wz), type); // on s'en souvient pour la sauvegarde
        aReconstruire.add(chunk);

        // Si le bloc est au bord, le chunk voisin peut avoir une face à montrer ou cacher
        if (lx == 0)                 marquer(cx - 1, cz);
        if (lx == Chunk.LARGEUR - 1) marquer(cx + 1, cz);
        if (lz == 0)                 marquer(cx, cz - 1);
        if (lz == Chunk.LARGEUR - 1) marquer(cx, cz + 1);
    }

    private void marquer(int cx, int cz) {
        Chunk chunk = getChunk(cx, cz);
        if (chunk != null) aReconstruire.add(chunk);
    }

    /** Donne les chunks à redessiner, et vide la liste. */
    public Set<Chunk> prendreChunksAReconstruire() {
        Set<Chunk> copie = new HashSet<>(aReconstruire);
        aReconstruire.clear();
        return copie;
    }
}