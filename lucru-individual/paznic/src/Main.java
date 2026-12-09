import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

/**
 * Programul principal - "Paznicul".
 * Leaga cele 3 laboratoare:
 *   Lab 1 (Ceas)     -> schimba utilizatorul si parola la fiecare 30 s + blocarea de 30 s
 *   Lab 5 (Firewall) -> deschide/inchide portul 8080 cu iptables
 *   Lab 7 (Docker)   -> totul ruleaza in containere (vezi docker-compose.yml)
 *
 * Doua servere HTTP:
 *   portul 9090 - API-ul pentru panoul de ADMIN (localhost:8091, prin nginx)
 *   portul 8080 - pagina de LOGIN pentru utilizator (localhost:8080), pazita de firewall
 */
public class Main {

    static final int PORT_API = 9090;
    static Ceas ceas;

    public static void main(String[] args) throws Exception {
        // Setarile vin din variabile de mediu (le da docker-compose.yml); altfel valori implicite
        Path date = Path.of(env("DATE", "date"));
        int interval = Integer.parseInt(env("INTERVAL", "30"));
        Files.createDirectories(date);

        Jurnal.init(date);                            // 1. jurnalul (date/autentificari.log)
        Credentiale.init(date);                       //    utilizator + parola (date/parole.txt)

        System.out.print(Firewall.initializeaza());   // 2. portul 8080 porneste BLOCAT
        Jurnal.noteaza("SISTEM", "pornit; portul " + Firewall.PORT + " e inchis");

        ceas = new Ceas(interval);
        ceas.porneste(Credentiale::schimba);          // 3. credentiale noi la fiecare "interval" secunde

        // 4. API-ul pentru panoul de admin (portul 9090)
        HttpServer api = HttpServer.create(new InetSocketAddress(PORT_API), 0);
        api.createContext("/api/stare", ex -> raspunde(ex, stareJson()));
        api.createContext("/api/firewall/adauga", ex -> actiune(ex, () -> {
            boolean eraDeschis = Firewall.deschis();
            String r = Firewall.adauga();
            if (!eraDeschis && Firewall.deschis()) Jurnal.noteaza("FIREWALL", "admin-ul a deschis portul " + Firewall.PORT);
            return r;
        }));
        api.createContext("/api/firewall/verifica", ex -> actiune(ex, Firewall::verifica));
        api.createContext("/api/firewall/sterge", ex -> actiune(ex, () -> {
            boolean eraDeschis = Firewall.deschis();
            String r = Firewall.sterge();
            if (eraDeschis) Jurnal.noteaza("FIREWALL", "admin-ul a inchis portul " + Firewall.PORT);
            return r;
        }));
        api.start();

        // 5. Pagina de login (portul 8080) - ajungi la ea DOAR daca firewall-ul te lasa
        HttpServer login = HttpServer.create(new InetSocketAddress(Integer.parseInt(Firewall.PORT)), 0);
        login.createContext("/", Login::trateaza);
        login.start();

        System.out.println("Paznicul a pornit. API admin pe " + PORT_API + ", login pe " + Firewall.PORT
                + ", credentiale noi la fiecare " + interval + " s");
    }

    /** Tot ce afiseaza panoul de admin, ca JSON. */
    static String stareJson() {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"interval\":").append(ceas.getIntervalSec()).append(',');
        sb.append("\"ramase\":").append(ceas.secundeRamase()).append(',');
        sb.append("\"schimbari\":").append(ceas.getNumarRulari()).append(',');
        sb.append("\"firewall\":").append(Firewall.deschis()).append(',');
        sb.append("\"blocat\":").append(Firewall.secundeBlocat()).append(',');
        sb.append("\"utilizator\":").append(text(Credentiale.getUtilizator())).append(',');
        sb.append("\"parola\":").append(text(Credentiale.getParola())).append(',');

        sb.append("\"reguli\":[");
        List<String[]> reguli = Firewall.reguli();
        for (int i = 0; i < reguli.size(); i++) {
            String[] r = reguli.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"nr\":").append(text(r[0])).append(",\"actiune\":").append(text(r[1]))
              .append(",\"prot\":").append(text(r[2])).append(",\"port\":").append(text(r[3])).append('}');
        }
        sb.append("],\"jurnal\":[");
        List<String> jurnal = Jurnal.ultimele();
        for (int i = 0; i < jurnal.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(text(jurnal.get(i)));
        }
        return sb.append("]}").toString();
    }

    /** Butoanele din panou trimit POST; rezultatul se intoarce ca JSON {"rezultat": "..."}. */
    static void actiune(HttpExchange ex, Supplier<String> f) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) { ex.sendResponseHeaders(405, -1); ex.close(); return; }
        raspunde(ex, "{\"rezultat\":" + text(f.get()) + "}");
    }

    static void raspunde(HttpExchange ex, String json) throws IOException {
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

    /** Pune textul intre ghilimele, cu caracterele speciale scapate (pentru JSON). */
    static String text(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                       .replace("\n", "\\n").replace("\t", "\\t") + "\"";
    }

    static String env(String nume, String implicit) {
        String v = System.getenv(nume);
        return v == null || v.isBlank() ? implicit : v;
    }
}
