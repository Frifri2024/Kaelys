package com.kaelys.ecrans;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.event.MouseButtonEvent;
import com.jme3.input.event.MouseMotionEvent;
import com.jme3.math.FastMath;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.ui.Picture;
import com.kaelys.save.Sauvegarde;
import com.kaelys.discord.Discord;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.Insets3f;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.component.IconComponent;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.event.DefaultMouseListener;
import com.simsilica.lemur.event.MouseEventControl;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Random;

/** Le menu de Kaelys : accueil, choix du monde, création, suppression, chargement. */
public class MenuState extends BaseAppState implements ActionListener {

    public static final String VERSION = "0.1.0";

    private static final int MONDES_PAR_PAGE = 5;
    private static final float LARGEUR_LISTE = 820;

    private enum Page { ACCUEIL, MONDES, CREATION, SUPPRESSION, CHARGEMENT }

    private SimpleApplication app;
    private InputManager input;
    private float largeur, hauteur;

    private final Node ecran = new Node("Menu");
    private final Node page = new Node("Page");
    private Fondu fondu;
    private Page pageActuelle;

    // Accueil : le logo qui flotte
    private Picture logo;
    private float hautLogo;
    private float temps = 0;

    // Choix du monde
    private String mondeSelectionne;
    private int decalage = 0;
    private float tempsDernierClic = -10;

    // Chargement : on attend quelques images pour que "Génération du monde" s'affiche
    private Sauvegarde aLancer;
    private int imagesAvantLancement = -1;

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
        input = app.getInputManager();
        largeur = app.getCamera().getWidth();
        hauteur = app.getCamera().getHeight();

        // Un voile sombre en haut et en bas, pour que le texte reste lisible sur le décor
        ecran.attachChild(Ui.image("Voile", "Interface/voile.png", largeur, hauteur));
        ecran.attachChild(page);

        Label version = Ui.petit("Kaelys " + VERSION);
        version.setLocalTranslation(16, 40, 1);
        ecran.attachChild(version);

        fondu = new Fondu(app.getAssetManager(), ecran, largeur, hauteur, 1f);
        fondu.vers(0f, 0.9f, null); // on arrive en douceur depuis le noir

        // La souris est visible et Lemur gère les clics
        input.setCursorVisible(true);
        GuiGlobals.getInstance().setCursorEventsEnabled(true);

        input.addMapping("MenuRetour", new KeyTrigger(KeyInput.KEY_ESCAPE));
        input.addMapping("MenuMoletteBas", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, true));
        input.addMapping("MenuMoletteHaut", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, false));
        input.addListener(this, "MenuRetour", "MenuMoletteBas", "MenuMoletteHaut");

        afficherAccueil();
        Discord.afficher("Dans le menu", null);
    }

    // =====================================================================
    //  Page ACCUEIL : le logo et les boutons principaux
    // =====================================================================

    private void afficherAccueil() {
        nouvellePage(Page.ACCUEIL);

        logo = Ui.image("Logo", "Interface/logo.png", 590, 180);
        hautLogo = Math.round(hauteur * 0.86f);
        page.attachChild(logo);

        Container boutons = colonne();
        boutons.addChild(Ui.bouton("Jouer", 420, this::afficherMondes));
        Button options = boutons.addChild(Ui.bouton("Options", 420, () -> { }));
        options.setEnabled(false); // pour plus tard !
        boutons.addChild(Ui.bouton("Quitter", 420, app::stop));
        Ui.centrer(boutons, largeur, Math.round(hauteur * 0.50f));
        page.attachChild(boutons);
    }

    // =====================================================================
    //  Page MONDES : la liste des mondes sauvegardés
    // =====================================================================

    private void afficherMondes() {
        nouvellePage(Page.MONDES);
        List<Sauvegarde.Resume> mondes = Sauvegarde.lister();

        // Par défaut, on sélectionne le monde joué le plus récemment
        if (mondeSelectionne == null || mondes.stream().noneMatch(m -> m.nom().equals(mondeSelectionne))) {
            mondeSelectionne = mondes.isEmpty() ? null : mondes.get(0).nom();
        }
        decalage = Math.max(0, Math.min(decalage, mondes.size() - MONDES_PAR_PAGE));

        Label titre = Ui.titre("Choisir un monde");
        Ui.centrer(titre, largeur, hauteur - 50);
        page.attachChild(titre);

        // Le panneau avec la liste
        Container liste = new Container();
        liste.setBackground(Ui.fond("panneau", 14, 14));

        if (mondes.isEmpty()) {
            Label vide = liste.addChild(new Label("Aucun monde pour l'instant."));
            vide.setPreferredSize(new Vector3f(LARGEUR_LISTE - 28, 0, 0));
            liste.addChild(Ui.petit("Crée ton premier monde pour commencer l'aventure !"));
        } else {
            SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm");
            int fin = Math.min(mondes.size(), decalage + MONDES_PAR_PAGE);
            for (Sauvegarde.Resume monde : mondes.subList(decalage, fin)) {
                liste.addChild(carteMonde(monde, format));
            }
            if (mondes.size() > MONDES_PAR_PAGE) {
                liste.addChild(Ui.petit("Molette : voir les autres mondes  (" + (decalage + 1) + "-" + fin
                        + " sur " + mondes.size() + ")"));
            }
        }
        float hautListe = hauteur - 130;
        Ui.centrer(liste, largeur, hautListe);
        page.attachChild(liste);

        // Les boutons sous la liste
        boolean choisi = mondeSelectionne != null;
        Container ligne1 = ligne();
        Button jouer = ligne1.addChild(Ui.bouton("Jouer ce monde", 400, () -> lancer(mondeSelectionne)));
        ligne1.addChild(Ui.bouton("Nouveau monde", 400, this::afficherCreation));
        Container ligne2 = ligne();
        Button supprimer = ligne2.addChild(Ui.boutonDanger("Supprimer", 400, this::afficherSuppression));
        ligne2.addChild(Ui.bouton("Retour", 400, this::afficherAccueil));
        jouer.setEnabled(choisi);
        supprimer.setEnabled(choisi);

        Container boutons = colonne();
        boutons.addChild(ligne1);
        boutons.addChild(ligne2);
        Ui.centrer(boutons, largeur, 170);
        page.attachChild(boutons);
    }

    /** Une "carte" cliquable pour un monde : icône, nom, date et graine. */
    private Container carteMonde(Sauvegarde.Resume monde, SimpleDateFormat format) {
        boolean selectionne = monde.nom().equals(mondeSelectionne);

        Container carte = new Container(new SpringGridLayout(Axis.X, Axis.Y, FillMode.Last, FillMode.Even));
        carte.setBackground(Ui.fond(selectionne ? "carte-selection" : "carte", 12, 9));
        carte.setInsets(new Insets3f(3, 0, 3, 0));
        carte.setPreferredSize(new Vector3f(LARGEUR_LISTE - 28, 88, 0));

        Label icone = carte.addChild(new Label(""));
        IconComponent image = new IconComponent("icone/kaelys-64.png");
        image.setIconSize(new Vector2f(60, 60));
        icone.setIcon(image);
        icone.setShadowColor(null);

        Container textes = carte.addChild(new Container());
        textes.setBackground(null);
        textes.setInsets(new Insets3f(0, 12, 0, 0));
        Label nom = textes.addChild(new Label(monde.nom()));
        if (selectionne) nom.setColor(Ui.DORE);
        textes.addChild(Ui.petit("Dernière partie le " + format.format(new Date(monde.derniereSauvegarde()))));

        // Un clic sélectionne le monde, un double-clic le lance
        MouseEventControl.addListenersToSpatial(carte, new DefaultMouseListener() {
            @Override
            protected void click(MouseButtonEvent event, Spatial target, Spatial capture) {
                boolean doubleClic = monde.nom().equals(mondeSelectionne) && temps - tempsDernierClic < 0.4f;
                tempsDernierClic = temps;
                Ui.jouerClic();
                if (doubleClic) {
                    lancer(monde.nom());
                } else {
                    mondeSelectionne = monde.nom();
                    afficherMondes();
                }
            }

            @Override
            public void mouseEntered(MouseMotionEvent event, Spatial target, Spatial capture) {
                if (!monde.nom().equals(mondeSelectionne)) nom.setColor(Ui.DORE);
            }

            @Override
            public void mouseExited(MouseMotionEvent event, Spatial target, Spatial capture) {
                if (!monde.nom().equals(mondeSelectionne)) nom.setColor(Ui.CREME);
            }
        });
        return carte;
    }

    // =====================================================================
    //  Page CREATION : nom et graine du nouveau monde
    // =====================================================================

    private void afficherCreation() {
        nouvellePage(Page.CREATION);

        Label titre = Ui.titre("Nouveau monde");
        Ui.centrer(titre, largeur, hauteur - 90);
        page.attachChild(titre);

        Container formulaire = new Container();
        formulaire.setBackground(Ui.fond("panneau", 28, 20));

        formulaire.addChild(new Label("Nom du monde"));
        TextField champNom = formulaire.addChild(new TextField(nomLibre()));
        champNom.setPreferredWidth(620);
        champNom.setSingleLine(true);

        formulaire.addChild(new Label(" "));
        formulaire.addChild(new Label("Graine"));
        formulaire.addChild(Ui.petit("Laisse vide pour un monde au hasard. Un mot marche aussi !"));
        TextField champGraine = formulaire.addChild(new TextField(""));
        champGraine.setPreferredWidth(620);
        champGraine.setSingleLine(true);

        Label erreur = formulaire.addChild(new Label(" "));
        erreur.setColor(Ui.ROUGE);

        Ui.centrer(formulaire, largeur, hauteur - 180);
        page.attachChild(formulaire);

        Container boutons = ligne();
        boutons.addChild(Ui.bouton("Créer le monde", 340, () -> {
            String nom = champNom.getText();
            String probleme = Sauvegarde.verifierNom(nom);
            if (probleme != null) {
                erreur.setText(probleme);
                return;
            }
            demarrer(Sauvegarde.creer(nom, lireGraine(champGraine.getText())));
        }));
        boutons.addChild(Ui.bouton("Annuler", 340, this::afficherMondes));
        Ui.centrer(boutons, largeur, 150);
        page.attachChild(boutons);

        GuiGlobals.getInstance().requestFocus(champNom); // on peut taper tout de suite
    }

    /** Propose "Nouveau monde", ou "Nouveau monde 2" s'il existe déjà... */
    private static String nomLibre() {
        String nom = "Nouveau monde";
        for (int i = 2; Sauvegarde.existe(nom); i++) nom = "Nouveau monde " + i;
        return nom;
    }

    /** Un nombre -> cette graine. Du texte -> une graine tirée du texte. Vide -> au hasard. */
    private static long lireGraine(String texte) {
        texte = texte.strip();
        if (texte.isEmpty()) return new Random().nextLong();
        try {
            return Long.parseLong(texte);
        } catch (NumberFormatException e) {
            return texte.hashCode();
        }
    }

    // =====================================================================
    //  Page SUPPRESSION : on demande confirmation
    // =====================================================================

    private void afficherSuppression() {
        nouvellePage(Page.SUPPRESSION);
        String nom = mondeSelectionne;

        Label titre = Ui.titre("Supprimer ce monde ?");
        Ui.centrer(titre, largeur, hauteur * 0.66f);
        page.attachChild(titre);

        Container message = new Container();
        message.setBackground(Ui.fond("panneau", 28, 18));
        Label leNom = message.addChild(new Label("« " + nom + " »"));
        leNom.setColor(Ui.DORE);
        message.addChild(Ui.petit("Il sera perdu pour toujours, avec tout ce que tu y as construit."));
        Ui.centrer(message, largeur, hauteur * 0.66f - 70);
        page.attachChild(message);

        Container boutons = ligne();
        boutons.addChild(Ui.boutonDanger("Supprimer", 300, () -> {
            try {
                Sauvegarde.supprimer(nom);
            } catch (IOException e) {
                System.err.println("Impossible de supprimer " + nom + " : " + e.getMessage());
            }
            mondeSelectionne = null;
            afficherMondes();
        }));
        boutons.addChild(Ui.bouton("Annuler", 300, this::afficherMondes));
        Ui.centrer(boutons, largeur, hauteur * 0.66f - 210);
        page.attachChild(boutons);
    }

    // =====================================================================
    //  Lancer une partie : fondu au noir, "Génération du monde", puis le jeu
    // =====================================================================

    private void lancer(String nom) {
        if (nom == null) return;
        try {
            demarrer(Sauvegarde.charger(nom));
        } catch (IOException e) {
            System.err.println("Impossible de charger " + nom + " : " + e.getMessage());
        }
    }

    private void demarrer(Sauvegarde sauvegarde) {
        if (pageActuelle == Page.CHARGEMENT) return;
        GuiGlobals.getInstance().requestFocus(null);
        fondu.vers(1f, 0.4f, () -> {
            nouvellePage(Page.CHARGEMENT);
            Label titre = Ui.titre("Génération du monde");
            Ui.centrer(titre, largeur, hauteur / 2f + 40);
            Label nom = Ui.petit(sauvegarde.getNom());
            Ui.centrer(nom, largeur, hauteur / 2f - 20);
            page.attachChild(titre);
            page.attachChild(nom);
            page.setLocalTranslation(0, 0, 60); // devant le voile noir
            aLancer = sauvegarde;
            imagesAvantLancement = 3;
        });
    }

    @Override
    public void update(float tpf) {
        temps += tpf;
        fondu.update(tpf);

        // Le logo flotte doucement, comme une île dans le ciel (par pas de 3 pixels : effet pixel art)
        if (pageActuelle == Page.ACCUEIL && logo != null) {
            float flottement = Math.round(FastMath.sin(temps * 1.4f) * 2f) * 3f;
            logo.setLocalTranslation(Math.round((largeur - 590) / 2f), hautLogo - 180 + flottement, 1);
        }

        if (imagesAvantLancement > 0 && --imagesAvantLancement == 0) {
            getStateManager().detach(getStateManager().getState(PanoramaState.class));
            getStateManager().detach(this);
            getStateManager().attach(new JeuState(aLancer));
        }
    }

    @Override
    public void onAction(String nom, boolean appuye, float tpf) {
        if (!appuye) return;
        switch (nom) {
            case "MenuRetour" -> {
                if (pageActuelle == Page.MONDES) afficherAccueil();
                else if (pageActuelle == Page.CREATION || pageActuelle == Page.SUPPRESSION) afficherMondes();
            }
            case "MenuMoletteBas" -> {
                if (pageActuelle == Page.MONDES) { decalage++; afficherMondes(); }
            }
            case "MenuMoletteHaut" -> {
                if (pageActuelle == Page.MONDES && decalage > 0) { decalage--; afficherMondes(); }
            }
            default -> { }
        }
    }

    // =====================================================================
    //  Outils
    // =====================================================================

    private void nouvellePage(Page nouvelle) {
        pageActuelle = nouvelle;
        page.detachAllChildren();
        page.setLocalTranslation(0, 0, 0);
        logo = null;
    }

    /** Un conteneur invisible qui empile ses éléments de haut en bas. */
    private static Container colonne() {
        Container c = new Container();
        c.setBackground(null);
        return c;
    }

    /** Un conteneur invisible qui aligne ses éléments de gauche à droite. */
    private static Container ligne() {
        Container c = new Container(new SpringGridLayout(Axis.X, Axis.Y));
        c.setBackground(null);
        return c;
    }

    @Override
    protected void cleanup(Application application) {
        input.deleteMapping("MenuRetour");
        input.deleteMapping("MenuMoletteBas");
        input.deleteMapping("MenuMoletteHaut");
        input.removeListener(this);
        ecran.removeFromParent();
    }

    @Override
    protected void onEnable() {
        app.getGuiNode().attachChild(ecran);
    }

    @Override
    protected void onDisable() {
        ecran.removeFromParent();
    }
}