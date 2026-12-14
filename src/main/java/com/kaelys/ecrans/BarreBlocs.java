package com.kaelys.ecrans;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.kaelys.world.BlockType;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;

/** La barre de blocs en bas de l'écran, avec le nom du bloc choisi qui apparaît puis s'efface. */
public class BarreBlocs {

    private static final float CASE = 66;     // taille d'une case
    private static final float ECART = 6;
    private static final float DUREE_NOM = 1.6f;

    private final Node noeud = new Node("Barre de blocs");
    private final Container[] cases;
    private final Label nom;
    private final float largeurEcran;
    private int selection = -1;
    private float tempsNom = 0;

    public BarreBlocs(AssetManager assets, BlockType[] blocs, float largeurEcran) {
        this.largeurEcran = largeurEcran;
        cases = new Container[blocs.length];
        float largeurTotale = blocs.length * CASE + (blocs.length - 1) * ECART;
        float x = Math.round((largeurEcran - largeurTotale) / 2f);

        Material mat = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setBoolean("VertexColor", true);

        for (int i = 0; i < blocs.length; i++) {
            Container c = new Container();
            c.setPreferredSize(new Vector3f(CASE, CASE, 0));
            c.setLocalTranslation(x, 16 + CASE, 1);
            noeud.attachChild(c);
            cases[i] = c;

            Geometry icone = new Geometry("Icône " + blocs[i], petitCube(blocs[i].getCouleur(), 40));
            icone.setMaterial(mat);
            icone.setLocalTranslation(x + CASE / 2f, 16 + CASE / 2f, 5);
            noeud.attachChild(icone);

            x += CASE + ECART;
        }

        nom = new Label("");
        noeud.attachChild(nom);
    }

    public Node getNoeud() {
        return noeud;
    }

    /** À chaque image : met en valeur la case choisie et fait disparaître le nom petit à petit. */
    public void update(float tpf, int nouvelleSelection, BlockType bloc) {
        if (nouvelleSelection != selection) {
            selection = nouvelleSelection;
            for (int i = 0; i < cases.length; i++) {
                cases[i].setBackground(Ui.fond(i == selection ? "case-selection" : "case"));
            }
            nom.setText(bloc.getNom());
            Vector3f taille = nom.getPreferredSize();
            nom.setLocalTranslation(Math.round((largeurEcran - taille.x) / 2f), 16 + CASE + 44, 1);
            tempsNom = DUREE_NOM;
        }
        tempsNom = Math.max(0, tempsNom - tpf);
        nom.setAlpha(Math.min(1f, tempsNom / 0.5f)); // s'efface pendant la dernière demi-seconde
    }

    /** Un petit cube vu de 3/4 : le dessus clair, les deux côtés plus sombres. */
    private static Mesh petitCube(ColorRGBA c, float taille) {
        float w = taille * 0.45f, h = taille * 0.5f;
        float[] pos = {
                0, h, 0,   -w, h / 2, 0,   0, 0, 0,    w, h / 2, 0,     // dessus
                -w, h / 2, 0, -w, -h / 2, 0, 0, -h, 0,  0, 0, 0,        // côté gauche
                0, 0, 0,    0, -h, 0,     w, -h / 2, 0, w, h / 2, 0     // côté droit
        };
        float[] lumieres = {1.0f, 0.78f, 0.62f};
        float[] col = new float[12 * 4 / 3 * 3];
        int k = 0;
        for (int face = 0; face < 3; face++) {
            for (int s = 0; s < 4; s++) {
                col[k++] = c.r * lumieres[face];
                col[k++] = c.g * lumieres[face];
                col[k++] = c.b * lumieres[face];
                col[k++] = 1f;
            }
        }
        int[] idx = {0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7, 8, 9, 10, 8, 10, 11};
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, pos);
        mesh.setBuffer(VertexBuffer.Type.Color, 4, col);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, idx);
        mesh.updateBound();
        return mesh;
    }
}