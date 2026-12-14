package com.kaelys;

import com.jme3.app.SimpleApplication;
import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.Label;

public class TestLemur extends SimpleApplication {

    private int clics = 0;

    public static void main(String[] args) {
        new TestLemur().start();
    }

    @Override
    public void simpleInitApp() {
        // Morceau 1 : démarrer Lemur et nettoyer l'écran
        GuiGlobals.initialize(this);

        setDisplayStatView(false);
        setDisplayFps(false);
        inputManager.setCursorVisible(true);

        // Morceau 2 : le panneau, le texte et le bouton
        Container panneau = new Container();

        Label texte = panneau.addChild(new Label("Clics : 0"));
        texte.setFontSize(32);

        Button bouton = panneau.addChild(new Button("Clique-moi"));
        bouton.setFontSize(32);

        // Morceau 4 : réagir au clic
        bouton.addClickCommands(source -> {
            clics++;
            texte.setText("Clics : " + clics);
        });

        // Morceau 3 : centrer le panneau puis l'afficher
        Vector3f taille = panneau.getPreferredSize();
        float x = (cam.getWidth()  - taille.x) / 2f;
        float y = (cam.getHeight() + taille.y) / 2f;
        panneau.setLocalTranslation(x, y, 0);

        guiNode.attachChild(panneau);
    }
}