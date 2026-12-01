import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Consumer;

/**
 * TIMERUL 3 - reactioneaza CU O PERIOADA INDICATA.
 *
 * Utilizatorul alege perioada (in secunde) si apasa "Porneste monitorizarea".
 * Actiunea de masurare este planificata cu
 *     timer.scheduleAtFixedRate(masurare, 0, perioada * 1000)
 * prima masurare are loc imediat, apoi cate una la fiecare perioada, pana la
 * apasarea butonului "Opreste" (timer.cancel()).
 * La fiecare executie se citesc din clasa Runtime memoria folosita si cea
 * totala a masinii virtuale Java si numarul de procesoare; valorile se
 * afiseaza intr-un tabel si intr-o bara de utilizare.
 */
public class TimerMonitor extends JPanel {

    private static final SimpleDateFormat ORA = new SimpleDateFormat("HH:mm:ss");

    private final Consumer<String> jurnal;
    private final JSpinner perioada = new JSpinner(new SpinnerNumberModel(2, 1, 60, 1));
    private final JButton porneste = new JButton("Porneste monitorizarea");
    private final JButton opreste = new JButton("Opreste");
    private final JProgressBar utilizare = new JProgressBar(0, 100);
    private final JTextArea masuratori = new JTextArea(8, 40);
    private Timer timer;
    private int numar;

    public TimerMonitor(Consumer<String> jurnal) {
        this.jurnal = jurnal;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel sus = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sus.add(new JLabel("Perioada (secunde):"));
        sus.add(perioada);
        sus.add(porneste);
        sus.add(opreste);
        opreste.setEnabled(false);

        utilizare.setStringPainted(true);
        utilizare.setString("Memoria JVM folosita: -");
        masuratori.setEditable(false);
        masuratori.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        add(sus, BorderLayout.NORTH);
        add(new JScrollPane(masuratori), BorderLayout.CENTER);
        add(utilizare, BorderLayout.SOUTH);

        porneste.addActionListener(e -> pornesteMonitorizarea());
        opreste.addActionListener(e -> opresteMonitorizarea());
    }

    private void pornesteMonitorizarea() {
        int secunde = (Integer) perioada.getValue();
        numar = 0;
        masuratori.setText(String.format("%-4s %-10s %-14s %-14s %s%n",
                "Nr", "Ora", "Folosita (MB)", "Totala (MB)", "Procesoare"));
        timer = new Timer("monitor", true);

        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                Runtime rt = Runtime.getRuntime();
                long totala = rt.totalMemory() / (1024 * 1024);
                long folosita = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
                int procent = (int) (100 * folosita / Math.max(totala, 1));
                numar++;
                String rand = String.format("%-4d %-10s %-14d %-14d %d%n", numar,
                        ORA.format(new Date()), folosita, totala, rt.availableProcessors());
                SwingUtilities.invokeLater(() -> {
                    masuratori.append(rand);
                    utilizare.setValue(procent);
                    utilizare.setString("Memoria JVM folosita: " + folosita + " / " + totala
                            + " MB (" + procent + "%)");
                });
            }
        }, 0, secunde * 1000L);                       // perioada indicata

        porneste.setEnabled(false);
        opreste.setEnabled(true);
        jurnal.accept("Monitor: masurare la fiecare " + secunde
                + " s (scheduleAtFixedRate(task, 0, " + secunde * 1000 + ")).");
    }

    private void opresteMonitorizarea() {
        if (timer != null) {
            timer.cancel();                           // oprire fortata
        }
        porneste.setEnabled(true);
        opreste.setEnabled(false);
        jurnal.accept("Monitor: oprit cu cancel() dupa " + numar + " masuratori.");
    }
}
