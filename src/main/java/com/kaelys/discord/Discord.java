package com.kaelys.discord;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Affiche "Joue à Kaelys" dans le profil Discord (la "Rich Presence").
 *
 * Le jeu parle directement à l'application Discord ouverte sur le PC, par un "tuyau" local
 * (\\.\pipe\discord-ipc-0 sous Windows). Si Discord n'est pas lancé, il ne se passe rien
 * et le jeu marche normalement. On réessaie de temps en temps, au cas où Discord s'ouvre plus tard.
 *
 * Tout se passe dans un fil (thread) à part, pour ne jamais ralentir le jeu.
 */
public final class Discord {

    /** L'"Application ID" de Kaelys, copié depuis le site Discord Developer Portal. */
    private static final String CLIENT_ID = "1582482688047325246";

    private static final String VERSION = "0.1.0";
    private static final float DELAI_RECONNEXION = 15f; // secondes

    // Les "opcodes" du protocole de Discord
    private static final int HANDSHAKE = 0;
    private static final int FRAME = 1;
    private static final int CLOSE = 2;

    private static final ExecutorService FIL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Discord");
        t.setDaemon(true); // ce fil ne doit pas empêcher le jeu de se fermer
        return t;
    });

    private static Tuyau tuyau;              // null = pas connecté
    private static String details, etat;     // ce qu'on veut afficher
    private static long debut;               // pour le chrono "depuis 12:34"
    private static float tempsAvantEssai = 0;
    private static volatile boolean connecte = false;

    private Discord() {
    }

    /**
     * Change ce qui est affiché sur Discord.
     * @param lesDetails la première ligne, par ex. "Dans le menu"
     * @param lEtat      la deuxième ligne (ou null pour rien)
     */
    public static void afficher(String lesDetails, String lEtat) {
        long maintenant = System.currentTimeMillis() / 1000;
        FIL.submit(() -> {
            details = lesDetails;
            etat = lEtat;
            debut = maintenant; // le chrono repart de zéro
            envoyerActivite();
        });
    }

    /** À appeler à chaque image : si Discord n'était pas ouvert, on réessaie de temps en temps. */
    public static void update(float tpf) {
        if (connecte || details == null) return;
        tempsAvantEssai -= tpf;
        if (tempsAvantEssai <= 0) {
            tempsAvantEssai = DELAI_RECONNEXION;
            FIL.submit(Discord::envoyerActivite);
        }
    }

    /** À appeler quand le jeu se ferme : Discord retire l'activité tout seul. */
    public static void fermer() {
        FIL.submit(Discord::deconnecter);
        FIL.shutdown();
    }

    // =====================================================================
    //  Tout ce qui suit tourne dans le fil "Discord"
    // =====================================================================

    private static void envoyerActivite() {
        if (details == null) return;
        try {
            if (tuyau == null) connecter();
            if (tuyau == null) return; // Discord n'est pas lancé

            StringBuilder activite = new StringBuilder();
            activite.append("{\"details\":").append(texte(details));
            if (etat != null) activite.append(",\"state\":").append(texte(etat));
            activite.append(",\"timestamps\":{\"start\":").append(debut).append('}');
            activite.append(",\"assets\":{\"large_image\":\"kaelys\",\"large_text\":")
                    .append(texte("Kaelys " + VERSION)).append("}}");

            String message = "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + ProcessHandle.current().pid()
                    + ",\"activity\":" + activite + "},\"nonce\":\"" + UUID.randomUUID() + "\"}";
            ecrire(FRAME, message);
            lire(); // la réponse de Discord (on la lit pour ne pas boucher le tuyau)
        } catch (IOException e) {
            System.out.println("Discord : connexion perdue (" + e.getMessage() + ")");
            deconnecter();
        }
    }

    /** Ouvre le tuyau vers Discord et se présente avec notre Application ID. */
    private static void connecter() throws IOException {
        for (int i = 0; i < 10; i++) { // Discord utilise discord-ipc-0, ou -1, -2... s'il y en a plusieurs
            Tuyau t = Tuyau.ouvrir(i);
            if (t == null) continue;
            tuyau = t;
            ecrire(HANDSHAKE, "{\"v\":1,\"client_id\":" + texte(CLIENT_ID) + "}");
            Reponse reponse = lire();
            if (reponse.op == CLOSE) {
                // Le plus souvent : l'Application ID n'est pas bon
                System.out.println("Discord a refusé la connexion : " + reponse.json);
                deconnecter();
                return;
            }
            connecte = true;
            System.out.println("Discord : connecté !");
            return;
        }
    }

    private static void deconnecter() {
        connecte = false;
        if (tuyau != null) {
            try {
                tuyau.close();
            } catch (IOException ignore) {
                // rien à faire
            }
            tuyau = null;
        }
    }

    // ---------- Le format des messages : [opcode][taille][texte JSON] ----------

    private static void ecrire(int op, String json) throws IOException {
        byte[] donnees = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer paquet = ByteBuffer.allocate(8 + donnees.length).order(ByteOrder.LITTLE_ENDIAN);
        paquet.putInt(op).putInt(donnees.length).put(donnees);
        tuyau.sortie().write(paquet.array());
        tuyau.sortie().flush();
    }

    private record Reponse(int op, String json) {}

    private static Reponse lire() throws IOException {
        DataInputStream entree = new DataInputStream(tuyau.entree());
        byte[] entete = new byte[8];
        entree.readFully(entete);
        ByteBuffer b = ByteBuffer.wrap(entete).order(ByteOrder.LITTLE_ENDIAN);
        int op = b.getInt();
        int taille = b.getInt();
        byte[] donnees = new byte[taille];
        entree.readFully(donnees);
        return new Reponse(op, new String(donnees, StandardCharsets.UTF_8));
    }

    /** Met un texte entre guillemets pour le JSON, en protégeant les caractères spéciaux. */
    private static String texte(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }

    // ---------- Le "tuyau" : un fichier spécial sous Windows, une socket sous Linux et macOS ----------

    private interface Tuyau extends Closeable {
        InputStream entree();
        OutputStream sortie();

        static Tuyau ouvrir(int numero) {
            String nom = "discord-ipc-" + numero;
            try {
                if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                    RandomAccessFile fichier = new RandomAccessFile("\\\\.\\pipe\\" + nom, "rw");
                    InputStream in = new InputStream() {
                        @Override public int read() throws IOException { return fichier.read(); }
                        @Override public int read(byte[] b, int off, int len) throws IOException { return fichier.read(b, off, len); }
                    };
                    OutputStream out = new OutputStream() {
                        @Override public void write(int b) throws IOException { fichier.write(b); }
                        @Override public void write(byte[] b, int off, int len) throws IOException { fichier.write(b, off, len); }
                    };
                    return new Tuyau() {
                        public InputStream entree() { return in; }
                        public OutputStream sortie() { return out; }
                        public void close() throws IOException { fichier.close(); }
                    };
                }
                // Linux / macOS : une socket dans le dossier temporaire
                for (String variable : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
                    String dossier = System.getenv(variable);
                    if (dossier == null) continue;
                    Path chemin = Path.of(dossier, nom);
                    if (!Files.exists(chemin)) continue;
                    SocketChannel canal = SocketChannel.open(StandardProtocolFamily.UNIX);
                    canal.connect(UnixDomainSocketAddress.of(chemin));
                    InputStream in = Channels.newInputStream(canal);
                    OutputStream out = Channels.newOutputStream(canal);
                    return new Tuyau() {
                        public InputStream entree() { return in; }
                        public OutputStream sortie() { return out; }
                        public void close() throws IOException { canal.close(); }
                    };
                }
            } catch (IOException e) {
                // ce numéro n'existe pas : on essaie le suivant
            }
            return null;
        }
    }
}