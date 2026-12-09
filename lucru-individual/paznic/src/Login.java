import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Pagina de LOGIN pentru utilizator - http://localhost:8080
 * Ajungi la ea DOAR daca admin-ul a deschis portul 8080 din firewall.
 *
 *  - date corecte -> "Bravo, te-ai logat!"  (se noteaza in jurnal)
 *  - date gresite -> portul pica (se sterge regula), blocare 30 s, credentialele se schimba imediat
 *
 * Utilizatorul si parola se schimba oricum la fiecare 30 s, deci dupa "Iesire"
 * ai nevoie de datele noi de la admin.
 */
public class Login {

    static final int BLOCARE_SEC = 30;

    /** GET / -> formularul; POST /login -> verificarea. */
    static void trateaza(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("POST")) verifica(ex);
        else trimite(ex, pagina("", ""));
    }

    static void verifica(HttpExchange ex) throws IOException {
        Map<String, String> date = citesteFormular(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String user = date.getOrDefault("user", "");
        String parola = date.getOrDefault("parola", "");
        String ip = ex.getRemoteAddress().getAddress().getHostAddress();

        // In timpul blocarii nu se accepta nicio incercare
        if (Firewall.secundeBlocat() > 0) {
            trimite(ex, pagina("eroare", "Accesul e blocat."));
            return;
        }

        if (Credentiale.corecte(user, parola)) {
            Jurnal.noteaza("LOGIN_OK", user + " | " + ip);
            trimite(ex, pagina("ok", "Bravo, te-ai logat ca <b>" + user + "</b>! Totul e OK."));
            return;
        }

        // GRESIT: pornim blocarea, trimitem raspunsul, apoi inchidem portul
        // (daca am inchide intai portul, raspunsul n-ar mai ajunge in browser)
        Firewall.blocatPana = System.currentTimeMillis() + BLOCARE_SEC * 1000L;
        trimite(ex, pagina("eroare", "Utilizator sau parola gresita! Accesul a fost inchis."));
        Firewall.sterge();
        Credentiale.schimba();
        Jurnal.noteaza("LOGIN_ESUAT", (user.isEmpty() ? "-" : user) + " | " + ip);
        Jurnal.noteaza("FIREWALL", "portul " + Firewall.PORT + " a picat, blocat " + BLOCARE_SEC + " s");
        Main.ceas.oDataDupa(BLOCARE_SEC, () ->       // timer-ul: dupa 30 s se poate deschide din nou
                Jurnal.noteaza("BLOCARE", "s-a terminat, portul " + Firewall.PORT + " poate fi deschis"));
    }

    /** Datele din formular: "user=x&parola=y" -> {user=x, parola=y} */
    static Map<String, String> citesteFormular(String s) {
        Map<String, String> m = new HashMap<>();
        for (String pereche : s.split("&")) {
            String[] kv = pereche.split("=", 2);
            if (kv.length == 2)
                m.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8).trim(),
                      URLDecoder.decode(kv[1], StandardCharsets.UTF_8).trim());
        }
        return m;
    }

    static void trimite(HttpExchange ex, String html) throws IOException {
        byte[] b = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

    /** Pagina HTML (tip = "" -> formularul, "ok" sau "eroare" -> mesajul). */
    static String pagina(String tip, String mesaj) {
        String continut = tip.isEmpty() ? """
                <form method="post" action="/login">
                  <label>Utilizator</label>
                  <input name="user" autocomplete="off" autofocus>
                  <label>Parola</label>
                  <input name="parola" type="password">
                  <button>Autentificare</button>
                </form>"""
                : "<div class=\"mesaj " + tip + "\">" + mesaj + "</div>"
                  + "<a class=\"btn\" href=\"/\">" + (tip.equals("ok") ? "Iesire" : "Inapoi") + "</a>";
        return """
                <!DOCTYPE html>
                <html lang="ro"><head><meta charset="UTF-8"><title>Autentificare</title>
                <style>
                  *{box-sizing:border-box}
                  body{margin:0;min-height:100vh;display:grid;place-items:center;background:#0b0e14;
                       font:14px/1.4 -apple-system,"Segoe UI",Roboto,Ubuntu,sans-serif;color:#d1d5db}
                  .cutie{background:#11151d;border:1px solid #1e2430;border-radius:6px;padding:28px;width:340px}
                  h1{margin:0 0 2px;font-size:18px;color:#f3f4f6} .sub{margin:0 0 20px;color:#8b93a3;font-size:13px}
                  label{display:block;font-size:12px;font-weight:600;color:#9ca3af;margin:0 0 4px}
                  input{display:block;width:100%;margin:0 0 14px;padding:8px 10px;border:1px solid #2a3140;
                        border-radius:4px;font-size:14px;background:#0b0e14;color:#f3f4f6} input:focus{outline:2px solid #2563eb;border-color:#2563eb}
                  button,.btn{display:block;width:100%;padding:9px;border:0;border-radius:4px;background:#2563eb;
                        color:#fff;font-weight:600;cursor:pointer;text-align:center;text-decoration:none}
                  .mesaj{padding:12px;border-radius:4px;margin-bottom:14px;font-weight:500}
                  .ok{background:#0d2a1f;color:#34d399;border:1px solid #14532d}
                  .eroare{background:#2a1214;color:#fca5a5;border:1px solid #5b1a1d}
                </style></head>
                <body><div class="cutie">
                  <h1>Autentificare</h1>
                  <p class="sub">Server protejat de firewall &middot; port 8080</p>
                  CONTINUT
                </div></body></html>""".replace("CONTINUT", continut);
    }
}
