package com.kaelys.ecrans;

import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.font.BitmapFont;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.texture.Texture;
import com.jme3.ui.Picture;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Insets3f;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.VAlignment;
import com.simsilica.lemur.component.TbtQuadBackgroundComponent;
import com.simsilica.lemur.style.Attributes;
import com.simsilica.lemur.style.ElementId;
import com.simsilica.lemur.style.Styles;

/** La boîte à outils de l'interface de Kaelys : polices, couleurs, boutons, panneaux. */
public final class Ui {

    public static final String STYLE = "kaelys";

    // La palette (reprise de l'icône)
    public static final ColorRGBA CREME  = new ColorRGBA(1.00f, 0.96f, 0.84f, 1f);
    public static final ColorRGBA DORE   = new ColorRGBA(1.00f, 0.85f, 0.54f, 1f);
    public static final ColorRGBA LAVANDE = new ColorRGBA(0.72f, 0.74f, 0.95f, 1f);
    public static final ColorRGBA GRIS   = new ColorRGBA(0.55f, 0.57f, 0.70f, 1f);
    public static final ColorRGBA ROUGE  = new ColorRGBA(1.00f, 0.60f, 0.55f, 1f);
    public static final ColorRGBA OMBRE  = new ColorRGBA(0.04f, 0.06f, 0.16f, 0.85f);

    /** Taille d'un "pixel" de l'interface : les textures sont dessinées en petit puis agrandies x3. */
    public static final float ECHELLE = 3f;

    private static AssetManager assets;
    private static BitmapFont policeTexte;
    private static BitmapFont policeTitre;
    private static AudioNode sonClic;

    private Ui() {
    }

    public static void initialiser(AssetManager assetManager) {
        assets = assetManager;
        policeTexte = police("Fonts/kaelys-texte.fnt");
        policeTitre = police("Fonts/kaelys-titre.fnt");

        // Le petit bruit des boutons
        sonClic = new AudioNode(assets, "Sons/clic.wav", AudioData.DataType.Buffer);
        sonClic.setPositional(false); // même volume partout, ce n'est pas un son "dans le monde"
        sonClic.setVolume(0.6f);
        Styles styles = GuiGlobals.getInstance().getStyles();

        Attributes tout = styles.getSelector(STYLE);
        tout.set("font", policeTexte);
        tout.set("fontSize", 30f);
        tout.set("color", CREME);
        tout.set("shadowColor", OMBRE);
        tout.set("shadowOffset", new Vector3f(2, -2, -0.1f));

        Attributes titre = styles.getSelector("titre", STYLE);
        titre.set("font", policeTitre);
        titre.set("fontSize", 50f);
        titre.set("color", DORE);
        titre.set("textHAlignment", HAlignment.Center);
        titre.set("shadowOffset", new Vector3f(3, -3, -0.1f));

        Attributes petit = styles.getSelector("petit", STYLE);
        petit.set("color", GRIS);

        Attributes champ = styles.getSelector(TextField.ELEMENT_ID, STYLE);
        champ.set("background", fond("champ"));
        champ.set("insets", new Insets3f(2, 0, 10, 0));
        champ.set("shadowColor", null);

        styles.setDefaultStyle(STYLE);
    }

    // ---------- Polices et textures ----------

    /** Charge une police pixel, sans flou : chaque pixel reste bien net. */
    private static BitmapFont police(String chemin) {
        BitmapFont police = assets.loadFont(chemin);
        for (int i = 0; i < police.getPageSize(); i++) {
            Texture t = police.getPage(i).getTextureParam("ColorMap").getTextureValue();
            t.setMagFilter(Texture.MagFilter.Nearest);
            t.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
        }
        return police;
    }

    public static Texture texture(String chemin) {
        TextureKey cle = new TextureKey(chemin, true); // true : l'image est dans le bon sens pour jME
        cle.setGenerateMips(false);
        Texture t = assets.loadTexture(cle);
        t.setMagFilter(Texture.MagFilter.Nearest);
        t.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
        return t;
    }

    /**
     * Un fond "9-slice" : les coins restent nets, seul le centre s'étire.
     * Toutes nos textures font 16 x 16 pixels, avec des bords de 4 pixels.
     */
    public static TbtQuadBackgroundComponent fond(String nom) {
        return TbtQuadBackgroundComponent.create(texture("Interface/" + nom + ".png"),
                ECHELLE, 4, 4, 12, 12, 0.01f, false);
    }

    /** Le même fond, avec une marge intérieure (l'espace entre le bord et le contenu). */
    public static TbtQuadBackgroundComponent fond(String nom, float margeX, float margeY) {
        TbtQuadBackgroundComponent fond = fond(nom);
        fond.setMargin(margeX, margeY);
        return fond;
    }

    /** Une image (logo, voile...) affichée sans flou. */
    public static Picture image(String nom, String chemin, float largeur, float hauteur) {
        Picture image = new Picture(nom);
        image.setTexture(assets, (com.jme3.texture.Texture2D) texture(chemin), true);
        image.setWidth(largeur);
        image.setHeight(hauteur);
        return image;
    }

    /** Joue le petit bruit de clic (plusieurs peuvent se superposer). */
    public static void jouerClic() {
        sonClic.playInstance();
    }

    // ---------- Composants ----------

    public static Label titre(String texte) {
        return new Label(texte, new ElementId("titre"));
    }

    public static Label petit(String texte) {
        return new Label(texte, new ElementId("petit"));
    }

    public static Button bouton(String texte, float largeur, Runnable action) {
        return creerBouton(texte, largeur, action, "bouton", "bouton-survol");
    }

    /** Un bouton rouge, pour les actions dangereuses (supprimer...). */
    public static Button boutonDanger(String texte, float largeur, Runnable action) {
        return creerBouton(texte, largeur, action, "bouton-danger", "bouton-danger-survol");
    }

    private static Button creerBouton(String texte, float largeur, Runnable action, String normal, String survol) {
        Button bouton = new Button(texte);
        bouton.setBackground(fond(normal));
        bouton.setTextHAlignment(HAlignment.Center);
        bouton.setTextVAlignment(VAlignment.Center);
        bouton.setPreferredSize(new Vector3f(largeur, 60, 0));
        bouton.setInsets(new Insets3f(6, 6, 6, 6)); // l'espace entre les boutons
        bouton.setHighlightColor(DORE);

        // La souris passe dessus : fond plus clair et liseré doré
        bouton.addCommands(Button.ButtonAction.HighlightOn, b -> {
            if (b.isEnabled()) b.setBackground(fond(survol));
        });
        bouton.addCommands(Button.ButtonAction.HighlightOff, b -> {
            if (b.isEnabled()) b.setBackground(fond(normal));
        });
        // Désactivé : grisé
        bouton.addCommands(Button.ButtonAction.Disabled, b -> {
            b.setBackground(fond("bouton-inactif"));
            b.setColor(GRIS);
        });
        bouton.addCommands(Button.ButtonAction.Enabled, b -> {
            b.setBackground(fond(normal));
            b.setColor(CREME);
        });
        bouton.addClickCommands(b -> {
            if (b.isEnabled()) {
                jouerClic();
                action.run();
            }
        });
        return bouton;
    }

    /** Place un élément centré horizontalement, avec son HAUT à la hauteur donnée. */
    public static void centrer(Panel element, float largeurEcran, float haut) {
        Vector3f taille = element.getPreferredSize();
        element.setLocalTranslation(Math.round((largeurEcran - taille.x) / 2f), Math.round(haut), 1);
    }
}