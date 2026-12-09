import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Jurnalul (logurile): fiecare eveniment se scrie in date/autentificari.log.
 * Fisierul e pe calculator (prin volum), deci logurile raman si dupa repornire.
 *
 * O linie arata asa:   2026-12-01 20:10:05 | LOGIN_OK | user562 | 172.18.0.1
 */
public class Jurnal {

    private static final DateTimeFormatter ORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final LinkedList<String> ultimele = new LinkedList<>();
    private static Path fisier;

    public static synchronized void init(Path folderDate) throws IOException {
        fisier = folderDate.resolve("autentificari.log");
        if (Files.exists(fisier)) {                         // incarcam ce era deja in fisier
            for (String linie : Files.readAllLines(fisier)) adaugaInLista(linie);
        }
    }

    /** tip = SISTEM, FIREWALL, LOGIN_OK, LOGIN_ESUAT, BLOCARE */
    public static synchronized void noteaza(String tip, String detalii) {
        String linie = LocalDateTime.now().format(ORA) + " | " + tip + " | " + detalii;
        System.out.println(linie);
        adaugaInLista(linie);
        try {
            Files.writeString(fisier, linie + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Nu pot scrie in jurnal: " + e.getMessage());
        }
    }

    private static void adaugaInLista(String linie) {
        ultimele.addFirst(linie);
        if (ultimele.size() > 50) ultimele.removeLast();
    }

    public static synchronized List<String> ultimele() { return new ArrayList<>(ultimele); }
}
