import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

/**
 * Utilizatorul si parola pentru pagina de login.
 * Se schimba AUTOMAT la fiecare 30 de secunde (le schimba Ceas-ul) si imediat dupa o parola gresita.
 * Valorile curente se salveaza in date/parole.txt, ca admin-ul sa le poata vedea.
 */
public class Credentiale {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String LITERE = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static Path fisier;
    private static volatile String utilizator = "";
    private static volatile String parola = "";

    public static void init(Path folderDate) {
        fisier = folderDate.resolve("parole.txt");
    }

    /** Genereaza utilizator + parola noi, random, si le salveaza in parole.txt. */
    public static synchronized void schimba() {
        utilizator = "user" + (100 + RANDOM.nextInt(900));      // ex: user562
        StringBuilder p = new StringBuilder();
        for (int i = 0; i < 10; i++) p.append(LITERE.charAt(RANDOM.nextInt(LITERE.length())));
        parola = p.toString();                                  // ex: g3dk9cLnaM
        try {
            Files.writeString(fisier, "utilizator: " + utilizator + "\nparola: " + parola + "\n");
        } catch (IOException e) {
            System.out.println("Nu pot scrie " + fisier + ": " + e.getMessage());
        }
    }

    /** Verifica datele introduse in formular. */
    public static synchronized boolean corecte(String u, String p) {
        return utilizator.equals(u) && parola.equals(p);
    }

    public static String getUtilizator() { return utilizator; }
    public static String getParola() { return parola; }
}
