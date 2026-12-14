package com.kaelys.rendu;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.shape.Sphere;
import com.jme3.util.BufferUtils;

import java.nio.FloatBuffer;

/** Un dôme de ciel en dégradé, qui suit la caméra. */
public class Ciel {

    /** Les couleurs d'un ciel : en haut, au milieu, à l'horizon, et la lueur du soleil. */
    public record Palette(ColorRGBA zenith, ColorRGBA milieu, ColorRGBA horizon, ColorRGBA soleil) {}

    /** Le ciel du menu : un coucher de soleil, comme l'icône de Kaelys. */
    public static final Palette CREPUSCULE = new Palette(
            new ColorRGBA(0.11f, 0.17f, 0.42f, 1f),
            new ColorRGBA(0.36f, 0.37f, 0.78f, 1f),
            new ColorRGBA(0.96f, 0.65f, 0.63f, 1f),
            new ColorRGBA(1.00f, 0.85f, 0.54f, 1f));

    /** Le ciel du jeu : une belle journée. */
    public static final Palette JOUR = new Palette(
            new ColorRGBA(0.23f, 0.47f, 0.86f, 1f),
            new ColorRGBA(0.47f, 0.69f, 0.95f, 1f),
            new ColorRGBA(0.80f, 0.89f, 0.98f, 1f),
            new ColorRGBA(1.00f, 0.97f, 0.85f, 1f));

    private static final float RAYON = 500f;

    private final Palette palette;
    private final Geometry dome;

    public Ciel(AssetManager assets, Palette palette, Vector3f directionSoleil) {
        this.palette = palette;
        Sphere sphere = new Sphere(32, 48, RAYON, false, true); // "true" = on la voit de l'intérieur
        Vector3f soleil = directionSoleil.normalize();

        // Une couleur par sommet, selon sa hauteur dans le ciel
        FloatBuffer positions = sphere.getFloatBuffer(VertexBuffer.Type.Position);
        int nombre = sphere.getVertexCount();
        FloatBuffer couleurs = BufferUtils.createFloatBuffer(nombre * 4);
        Vector3f p = new Vector3f();
        for (int i = 0; i < nombre; i++) {
            p.set(positions.get(i * 3), positions.get(i * 3 + 1), positions.get(i * 3 + 2)).normalizeLocal();
            ColorRGBA c = couleurA(p.y);

            // Lueur autour du soleil
            float lueur = FastMath.pow(Math.max(0f, p.dot(soleil)), 12f) * 0.8f;
            c.interpolateLocal(palette.soleil(), lueur);

            couleurs.put(c.r).put(c.g).put(c.b).put(1f);
        }
        couleurs.flip();
        sphere.setBuffer(VertexBuffer.Type.Color, 4, couleurs);

        Material mat = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setBoolean("VertexColor", true);
        mat.getAdditionalRenderState().setDepthWrite(false);

        dome = new Geometry("Ciel", sphere);
        dome.setMaterial(mat);
        dome.setQueueBucket(RenderQueue.Bucket.Sky); // toujours dessiné derrière tout le reste
        dome.setCullHint(Spatial.CullHint.Never);
    }

    /** La couleur du ciel selon la hauteur : -1 = sous nos pieds, 0 = horizon, 1 = tout en haut. */
    private ColorRGBA couleurA(float hauteur) {
        if (hauteur <= 0) return palette.horizon().clone();
        if (hauteur < 0.3f) {
            float t = hauteur / 0.3f;
            return palette.horizon().clone().interpolateLocal(palette.milieu(), t * t * (3 - 2 * t));
        }
        float t = (hauteur - 0.3f) / 0.7f;
        return palette.milieu().clone().interpolateLocal(palette.zenith(), (float) Math.sqrt(t));
    }

    public Spatial getSpatial() {
        return dome;
    }

    /** La couleur du brouillard doit être celle de l'horizon, pour que le décor s'y fonde. */
    public ColorRGBA getCouleurBrouillard() {
        return palette.horizon();
    }

    /** Le ciel reste centré sur la caméra : on ne l'atteint jamais. */
    public void suivre(Camera cam) {
        dome.setLocalTranslation(cam.getLocation());
    }
}