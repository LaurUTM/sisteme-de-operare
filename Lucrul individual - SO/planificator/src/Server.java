import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Server {
    static Simulare simulare;

    static void porneste(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/start", Server::start);
        server.createContext("/api/control", Server::control);
        server.createContext("/api/stare", Server::stare);
        server.start();
        System.out.println("Serverul a pornit pe portul " + port);
    }

    static void start(HttpExchange cerere) throws IOException {
        try {
            Map<String, String> p = parametri(cerere);
            int alg = Integer.parseInt(p.get("alg"));
            int[] zone = numere(p.get("zone"));
            int[] procese = numere(p.get("procese"));
            if (alg < 1 || alg > 4) {
                throw new IllegalArgumentException();
            }
            if (simulare != null) {
                simulare.opresteTimer();
            }
            simulare = new Simulare(alg, zone, procese);
            System.out.println(
                    "Simulare noua: algoritmul " + alg + ", " + zone.length + " zone, " + procese.length + " procese");
            raspunde(cerere, 200, dateComplete());
        } catch (Exception e) {
            raspunde(cerere, 400, "{\"eroare\":\"Date introduse gresit\"}");
        }
    }

    static void control(HttpExchange cerere) throws IOException {
        if (simulare == null) {
            raspunde(cerere, 400, "{\"eroare\":\"Simularea nu este pornita\"}");
            return;
        }
        Map<String, String> p = parametri(cerere);
        String actiune = p.getOrDefault("actiune", "");
        if (actiune.equals("urmator")) {
            simulare.opresteTimer();
            simulare.urmator();
        } else if (actiune.equals("inapoi")) {
            simulare.opresteTimer();
            simulare.inapoi();
        } else if (actiune.equals("inceput")) {
            simulare.opresteTimer();
            simulare.inceput();
        } else if (actiune.equals("timer")) {
            int viteza = Integer.parseInt(p.getOrDefault("viteza", "1000"));
            simulare.pornesteTimer(Math.max(200, Math.min(5000, viteza)));
        } else if (actiune.equals("pauza")) {
            simulare.opresteTimer();
        }
        raspunde(cerere, 200, stareScurta());
    }

    static void stare(HttpExchange cerere) throws IOException {
        if (simulare == null) {
            raspunde(cerere, 200, "{\"pornit\":false}");
        } else {
            raspunde(cerere, 200, stareScurta());
        }
    }

    static String stareScurta() {
        return "{\"pornit\":true,\"pas\":" + simulare.pas + ",\"ultimulPas\":" + simulare.ultimulPas
                + ",\"automat\":" + simulare.automat + "}";
    }

    static String dateComplete() {
        List<String> bucati = new ArrayList<>();
        for (Pas pas : simulare.pasi) {
            bucati.add(pas.json());
        }
        return "{\"pornit\":true,\"alg\":" + simulare.alg + ",\"pas\":" + simulare.pas
                + ",\"ultimulPas\":" + simulare.ultimulPas + ",\"automat\":" + simulare.automat
                + ",\"zone\":" + Pas.lista(simulare.zone) + ",\"procese\":" + Pas.lista(simulare.procese)
                + ",\"pasi\":[" + String.join(",", bucati) + "]}";
    }

    static int[] numere(String text) {
        String[] bucati = text.trim().split("[,\\s]+");
        if (bucati.length < 1 || bucati.length > 30) {
            throw new IllegalArgumentException();
        }
        int[] rezultat = new int[bucati.length];
        for (int i = 0; i < bucati.length; i++) {
            rezultat[i] = Integer.parseInt(bucati[i]);
            if (rezultat[i] < 1 || rezultat[i] > 9999) {
                throw new IllegalArgumentException();
            }
        }
        return rezultat;
    }

    static Map<String, String> parametri(HttpExchange cerere) {
        Map<String, String> rezultat = new HashMap<>();
        String text = cerere.getRequestURI().getRawQuery();
        if (text == null) {
            return rezultat;
        }
        for (String pereche : text.split("&")) {
            String[] kv = pereche.split("=", 2);
            if (kv.length == 2) {
                rezultat.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return rezultat;
    }

    static void raspunde(HttpExchange cerere, int cod, String text) throws IOException {
        byte[] octeti = text.getBytes(StandardCharsets.UTF_8);
        cerere.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        cerere.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        cerere.sendResponseHeaders(cod, octeti.length);
        OutputStream iesire = cerere.getResponseBody();
        iesire.write(octeti);
        iesire.close();
    }
}