package com.kaelys.save;

import com.kaelys.player.PlayerController;
import com.kaelys.world.BlockType;
import com.kaelys.world.Position;
import com.kaelys.world.World;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Une partie sauvegardée. Sur le disque, c'est un dossier :
 *   C:\Users\<toi>\.kaelys\sauvegardes\<nom>\
 *       partie.properties   -> graine, position du joueur...
 *       modifications.dat   -> les blocs cassés ou posés
 */
public class Sauvegarde {

    public static final Path DOSSIER_SAUVEGARDES =
            Path.of(System.getProperty("user.home"), ".kaelys", "sauvegardes");

    private static final String FICHIER_INFOS = "partie.properties";
    private static final String FICHIER_MODIFS = "modifications.dat";

    private final String nom;
    private final Path dossier;
    private long graine;

    // Position du joueur (positionConnue = false pour une partie toute neuve)
    private boolean positionConnue = false;
    private float joueurX, joueurY, joueurZ, lacet, tangage;

    private Map<Position, BlockType> modifications = new HashMap<>();

    private Sauvegarde(String nom) {
        this.nom = nom;
        this.dossier = DOSSIER_SAUVEGARDES.resolve(nom);
    }

    /** Le résumé d'une partie, pour l'afficher dans le menu (sans charger tous les blocs). */
    public record Resume(String nom, long graine, long derniereSauvegarde) {}

    // ---------- Lister / vérifier / supprimer ----------

    /** Toutes les parties sauvegardées, la plus récente en premier. */
    public static List<Resume> lister() {
        List<Resume> parties = new ArrayList<>();
        if (!Files.isDirectory(DOSSIER_SAUVEGARDES)) return parties;

        try (Stream<Path> dossiers = Files.list(DOSSIER_SAUVEGARDES)) {
            for (Path dossier : dossiers.toList()) {
                Path fichier = dossier.resolve(FICHIER_INFOS);
                if (!Files.exists(fichier)) continue;
                try (InputStream in = Files.newInputStream(fichier)) {
                    Properties infos = new Properties();
                    infos.load(in);
                    parties.add(new Resume(
                            dossier.getFileName().toString(),
                            Long.parseLong(infos.getProperty("graine", "0")),
                            Long.parseLong(infos.getProperty("derniereSauvegarde", "0"))));
                } catch (IOException | NumberFormatException e) {
                    System.out.println("Sauvegarde illisible ignorée : " + dossier);
                }
            }
        } catch (IOException e) {
            System.err.println("Impossible de lire les sauvegardes : " + e.getMessage());
        }
        parties.sort(Comparator.comparingLong(Resume::derniereSauvegarde).reversed());
        return parties;
    }

    /** Vérifie un nom de partie. Renvoie un message d'erreur, ou null si le nom est bon. */
    public static String verifierNom(String nom) {
        if (nom == null || nom.isBlank()) return "Donne un nom à ta partie.";
        if (!nom.equals(nom.strip())) return "Pas d'espace au début ni à la fin du nom.";
        if (nom.length() > 32) return "Le nom est trop long (32 caractères max).";
        if (nom.matches(".*[\\\\/:*?\"<>|].*") || nom.endsWith(".")) {
            return "Ces caractères sont interdits : \\ / : * ? \" < > |";
        }
        try {
            if (existe(nom)) return "Une partie porte déjà ce nom.";
        } catch (InvalidPathException e) {
            return "Ce nom contient des caractères non autorisés.";
        }
        return null;
    }

    /** Supprime une partie et tous ses fichiers. */
    public static void supprimer(String nom) throws IOException {
        Path dossier = DOSSIER_SAUVEGARDES.resolve(nom);
        if (!Files.exists(dossier)) return;
        try (Stream<Path> fichiers = Files.walk(dossier)) {
            // On supprime du plus profond au moins profond : les fichiers, puis le dossier
            for (Path p : fichiers.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }

    // ---------- Créer / charger ----------

    public static boolean existe(String nom) {
        return Files.exists(DOSSIER_SAUVEGARDES.resolve(nom).resolve(FICHIER_INFOS));
    }

    /** Une nouvelle partie (rien n'est écrit sur le disque avant le premier enregistrement). */
    public static Sauvegarde creer(String nom, long graine) {
        Sauvegarde s = new Sauvegarde(nom);
        s.graine = graine;
        return s;
    }

    public static Sauvegarde charger(String nom) throws IOException {
        Sauvegarde s = new Sauvegarde(nom);

        // 1. Les infos de la partie
        Properties infos = new Properties();
        try (InputStream in = Files.newInputStream(s.dossier.resolve(FICHIER_INFOS))) {
            infos.load(in);
        }
        s.graine = Long.parseLong(infos.getProperty("graine"));
        if (infos.getProperty("joueur.x") != null) {
            s.positionConnue = true;
            s.joueurX = Float.parseFloat(infos.getProperty("joueur.x"));
            s.joueurY = Float.parseFloat(infos.getProperty("joueur.y"));
            s.joueurZ = Float.parseFloat(infos.getProperty("joueur.z"));
            s.lacet = Float.parseFloat(infos.getProperty("joueur.lacet", "0"));
            s.tangage = Float.parseFloat(infos.getProperty("joueur.tangage", "0"));
        }

        // 2. Les blocs modifiés
        Path fichierModifs = s.dossier.resolve(FICHIER_MODIFS);
        if (Files.exists(fichierModifs)) {
            try (DataInputStream in = new DataInputStream(
                    new BufferedInputStream(Files.newInputStream(fichierModifs)))) {
                int nombre = in.readInt();
                for (int i = 0; i < nombre; i++) {
                    int x = in.readInt();
                    int y = in.readInt();
                    int z = in.readInt();
                    String type = in.readUTF();
                    try {
                        s.modifications.put(new Position(x, y, z), BlockType.valueOf(type));
                    } catch (IllegalArgumentException e) {
                        // Un type de bloc qui n'existe plus dans le jeu : on l'ignore
                        System.out.println("Bloc inconnu ignoré : " + type);
                    }
                }
            }
        }
        return s;
    }

    // ---------- Enregistrer ----------

    /** Écrit l'état actuel du monde et du joueur sur le disque. */
    public void enregistrer(World monde, PlayerController joueur) throws IOException {
        Files.createDirectories(dossier);

        // 1. Les infos de la partie
        Properties infos = new Properties();
        infos.setProperty("nom", nom);
        infos.setProperty("graine", Long.toString(monde.getGraine()));
        infos.setProperty("joueur.x", Float.toString(joueur.getPosition().x));
        infos.setProperty("joueur.y", Float.toString(joueur.getPosition().y));
        infos.setProperty("joueur.z", Float.toString(joueur.getPosition().z));
        infos.setProperty("joueur.lacet", Float.toString(joueur.getLacet()));
        infos.setProperty("joueur.tangage", Float.toString(joueur.getTangage()));
        infos.setProperty("derniereSauvegarde", Long.toString(System.currentTimeMillis()));

        Path tmpInfos = dossier.resolve(FICHIER_INFOS + ".tmp");
        try (OutputStream out = Files.newOutputStream(tmpInfos)) {
            infos.store(out, "Partie Kaelys");
        }

        // 2. Les blocs modifiés
        Path tmpModifs = dossier.resolve(FICHIER_MODIFS + ".tmp");
        Map<Position, BlockType> modifs = monde.getModifications();
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(tmpModifs)))) {
            out.writeInt(modifs.size());
            for (Map.Entry<Position, BlockType> m : modifs.entrySet()) {
                out.writeInt(m.getKey().x());
                out.writeInt(m.getKey().y());
                out.writeInt(m.getKey().z());
                out.writeUTF(m.getValue().name()); // le NOM du bloc, pas son numéro
            }
        }

        // 3. On remplace les anciens fichiers seulement quand les nouveaux sont complets :
        //    si le jeu plante pendant l'écriture, l'ancienne sauvegarde reste intacte.
        Files.move(tmpInfos, dossier.resolve(FICHIER_INFOS), StandardCopyOption.REPLACE_EXISTING);
        Files.move(tmpModifs, dossier.resolve(FICHIER_MODIFS), StandardCopyOption.REPLACE_EXISTING);

        modifications = new HashMap<>(modifs);
        positionConnue = true;
        System.out.println("Partie \"" + nom + "\" sauvegardée (" + modifs.size() + " blocs modifiés)");
    }

    // ---------- Accès ----------

    public String getNom() { return nom; }
    public long getGraine() { return graine; }
    public Map<Position, BlockType> getModifications() { return modifications; }
    public boolean isPositionConnue() { return positionConnue; }
    public float getJoueurX() { return joueurX; }
    public float getJoueurY() { return joueurY; }
    public float getJoueurZ() { return joueurZ; }
    public float getLacet() { return lacet; }
    public float getTangage() { return tangage; }
}