package com.kaelys.player;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.kaelys.rendu.Cubes;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Les éclats de bloc.
 *  - Les "miettes" sautent pendant qu'on frappe un bloc, puis tombent et disparaissent.
 *  - Quand le bloc casse, il éclate en morceaux qui sont ASPIRÉS vers la main du joueur :
 *    c'est la mécanique de Kaelys, on récupère la matière du bloc.
 */
public class Eclats {

    private static final float GRAVITE = 16f;

    private static class Eclat {
        Geometry geo;
        Vector3f vitesse;
        Vector3f rotation;   // vitesse de rotation sur chaque axe
        float taille;
        float age = 0;
        float vie;           // pour les miettes : durée avant de disparaître
        boolean aspire;      // true = morceau du bloc cassé, il vole vers la main
    }

    private final Node noeud = new Node("Eclats");
    private final Material materiau;
    private final List<Eclat> eclats = new ArrayList<>();
    private final Random hasard = new Random();
    private int absorbes = 0;

    public Eclats(AssetManager assets, Node parent) {
        materiau = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        materiau.setBoolean("VertexColor", true);
        parent.attachChild(noeud);
    }

    /** Quelques miettes qui sautent de la face qu'on frappe. */
    public void miettes(Vector3f point, Vector3f normale, ColorRGBA couleur, int nombre) {
        for (int i = 0; i < nombre; i++) {
            Vector3f vitesse = normale.mult(1.5f + hasard.nextFloat() * 1.5f)
                    .addLocal(aleatoire(1.6f)).addLocal(0, 2.2f, 0);
            ajouter(point.add(aleatoire(0.3f)), vitesse, couleur, 0.06f + hasard.nextFloat() * 0.05f, false,
                    0.35f + hasard.nextFloat() * 0.25f);
        }
    }

    /** Le bloc éclate : ses morceaux partent dans tous les sens, puis sont aspirés vers la main. */
    public void eclater(int x, int y, int z, ColorRGBA couleur) {
        Vector3f centre = new Vector3f(x + 0.5f, y + 0.5f, z + 0.5f);
        for (int i = 0; i < 14; i++) {
            Vector3f depart = centre.add(aleatoire(0.7f));
            Vector3f vitesse = depart.subtract(centre).multLocal(6f).addLocal(0, 2.5f + hasard.nextFloat() * 2f, 0);
            ajouter(depart, vitesse, couleur, 0.14f + hasard.nextFloat() * 0.1f, true, 2.5f);
        }
    }

    /** À chaque image. "main" = la position de la main dans le monde, là où les morceaux sont aspirés. */
    public void update(float tpf, Vector3f main) {
        Iterator<Eclat> it = eclats.iterator();
        while (it.hasNext()) {
            Eclat e = it.next();
            e.age += tpf;
            Vector3f position = e.geo.getLocalTranslation().clone();
            float echelle = 1f;

            if (e.aspire && e.age > 0.25f) {
                // Après un petit envol, la main attire le morceau de plus en plus fort
                Vector3f vers = main.subtract(position);
                float distance = vers.length();
                if (distance < 0.3f || e.age > e.vie) {
                    supprimer(e, it);
                    if (distance < 0.3f) absorbes++;
                    continue;
                }
                float force = 5f + (e.age - 0.25f) * 30f;
                e.vitesse.interpolateLocal(vers.normalizeLocal().multLocal(force), Math.min(1f, tpf * 9f));
                echelle = FastMath.clamp(distance / 1.2f, 0.35f, 1f); // il rapetisse en approchant
            } else {
                e.vitesse.y -= GRAVITE * tpf;
                e.vitesse.multLocal(1f - Math.min(1f, tpf * 1.5f)); // un peu de frottement de l'air
                if (!e.aspire) {
                    if (e.age > e.vie) {
                        supprimer(e, it);
                        continue;
                    }
                    echelle = Math.min(1f, (e.vie - e.age) / 0.15f); // rapetisse avant de disparaître
                }
            }

            position.addLocal(e.vitesse.mult(tpf));
            e.geo.setLocalTranslation(position);
            e.geo.rotate(e.rotation.x * tpf, e.rotation.y * tpf, e.rotation.z * tpf);
            e.geo.setLocalScale(echelle);
        }
    }

    /** Combien de morceaux sont arrivés dans la main depuis le dernier appel. */
    public int prendreAbsorbes() {
        int n = absorbes;
        absorbes = 0;
        return n;
    }

    public void detacher() {
        noeud.removeFromParent();
    }

    // ---------- Outils ----------

    private void ajouter(Vector3f position, Vector3f vitesse, ColorRGBA couleur, float taille, boolean aspire, float vie) {
        // Chaque éclat a une couleur un tout petit peu différente : plus naturel
        float nuance = 0.88f + hasard.nextFloat() * 0.2f;
        ColorRGBA c = new ColorRGBA(Math.min(1f, couleur.r * nuance), Math.min(1f, couleur.g * nuance),
                Math.min(1f, couleur.b * nuance), 1f);

        Eclat e = new Eclat();
        e.geo = new Geometry("Eclat", Cubes.cube(taille, c));
        e.geo.setMaterial(materiau);
        e.geo.setLocalTranslation(position);
        e.vitesse = vitesse;
        e.rotation = aleatoire(14f);
        e.taille = taille;
        e.aspire = aspire;
        e.vie = vie;
        noeud.attachChild(e.geo);
        eclats.add(e);
    }

    private void supprimer(Eclat e, Iterator<Eclat> it) {
        e.geo.removeFromParent();
        it.remove();
    }

    /** Un vecteur au hasard entre -max/2 et +max/2 sur chaque axe. */
    private Vector3f aleatoire(float max) {
        return new Vector3f((hasard.nextFloat() - 0.5f) * max, (hasard.nextFloat() - 0.5f) * max,
                (hasard.nextFloat() - 0.5f) * max);
    }
}