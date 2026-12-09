import java.io.BufferedReader;
import java.io.InputStreamReader;


public class Firewall {

    static final String PORT = "8080";
    static final String ACCEPT = "INPUT -p tcp --dport " + PORT + " -j ACCEPT";
    static final String REJECT = "INPUT -p tcp --dport " + PORT + " -j REJECT --reject-with tcp-reset";

    /** Pana cand (ms) e interzisa redeschiderea portului; 0 = nu e blocat. */
    static volatile long blocatPana = 0;

    /** La pornire: curatam regulile vechi si blocam portul. */
    public static String initializeaza() {
        while (cod("iptables -D " + ACCEPT) == 0) { }
        while (cod("iptables -D " + REJECT) == 0) { }
        return ruleaza("iptables -A " + REJECT);
    }

    /** Portul e deschis daca exista regula ACCEPT (iptables -C intoarce 0). */
    public static boolean deschis() {
        return cod("iptables -C " + ACCEPT) == 0;
    }

    public static String adauga() {
        if (secundeBlocat() > 0)
            return "REFUZAT: cineva a gresit parola. Portul poate fi deschis peste " + secundeBlocat() + " s.\n\n" + lista();
        if (deschis()) return "Regula exista deja, portul e deschis.\n\n" + lista();
        return ruleaza("iptables -I " + ACCEPT.replace("INPUT", "INPUT 1")) + "\n" + lista(); // -I INPUT 1 = pune regula prima
    }

    public static String sterge() {
        if (!deschis()) return "Regula nu exista, portul e deja inchis.\n\n" + lista();
        return ruleaza("iptables -D " + ACCEPT) + "\n" + lista();
    }

    public static String verifica() {
        return (deschis() ? "Portul " + PORT + " e DESCHIS (regula ACCEPT exista).\n\n"
                          : "Portul " + PORT + " e INCHIS (doar regula REJECT).\n\n") + lista();
    }

    /** Cate secunde mai dureaza blocarea dupa o parola gresita. */
    public static long secundeBlocat() {
        return Math.max(0, (blocatPana - System.currentTimeMillis() + 999) / 1000);
    }

    /** Regulile din INPUT, ca tabel: fiecare rand = {nr, actiune, protocol, port}. */
    public static java.util.List<String[]> reguli() {
        java.util.List<String[]> r = new java.util.ArrayList<>();
        StringBuilder out = new StringBuilder();
        executa("iptables -L INPUT -n --line-numbers", out);
        for (String linie : out.toString().split("\n")) {
            String[] c = linie.trim().split("\\s+");
            if (c.length > 1 && c[0].matches("\\d+")) {          // randurile care incep cu numarul regulii
                String port = linie.contains("dpt:") ? linie.replaceAll(".*dpt:(\\d+).*", "$1") : "*";
                r.add(new String[]{c[0], c[1], c[2].equals("6") ? "tcp" : c[2], port});
            }
        }
        return r;
    }

    /** Toate regulile din lantul INPUT. */
    private static String lista() {
        return ruleaza("iptables -L INPUT -n --line-numbers");
    }

    /** Ruleaza comanda si intoarce ce a afisat ea. */
    static String ruleaza(String comanda) {
        StringBuilder out = new StringBuilder("> " + comanda + "\n");
        int c = executa(comanda, out);
        return out.append("Cod de terminare: ").append(c).append('\n').toString();
    }

    /** Ruleaza comanda si intoarce doar codul de terminare (0 = succes). */
    static int cod(String comanda) {
        return executa(comanda, new StringBuilder());
    }

    private static int executa(String comanda, StringBuilder out) {
        try {
            Process p = new ProcessBuilder(comanda.split(" ")).redirectErrorStream(true).start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String linie;
                while ((linie = r.readLine()) != null) out.append(linie).append('\n');
            }
            return p.waitFor();
        } catch (Exception e) {
            out.append("Eroare: ").append(e.getMessage()).append('\n');
            return -1;
        }
    }
}
