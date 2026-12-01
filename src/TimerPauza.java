import javax.swing.*;
import java.awt.*;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Consumer;

/**
 * TIMERUL 1 - reactioneaza DUPA UN ANUMIT INTERVAL de timp.
 *
 * Utilizatorul alege durata pauzei (in secunde) si apasa "Porneste pauza".
 * Pe acelasi obiect Timer se planifica doua actiuni:
 *  - schedule(sfarsit, durata)         -> o singura executie, dupa interval;
 *  - schedule(numaratoare, 0, 1000)    -> actualizeaza la fiecare secunda
 *                                         timpul ramas si bara de progres.
 * Cand pauza se termina, sfarsit apeleaza timer.cancel(), care opreste si
 * actiunea de numaratoare. Butonul "Anuleaza" opreste fortat timerul.
 */
public class TimerPauza extends JPanel {

    private final Consumer<String> jurnal;
    private final JSpinner secunde = new JSpinner(new SpinnerNumberModel(10, 1, 3600, 1));
    private final JButton porneste = new JButton("Porneste pauza");
    private final JButton anuleaza = new JButton("Anuleaza");
    private final JLabel stare = new JLabel("Alege durata pauzei si apasa Porneste.");
    private final JProgressBar progres = new JProgressBar(0, 100);
    private Timer timer;

    public TimerPauza(Consumer<String> jurnal) {
        this.jurnal = jurnal;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel sus = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sus.add(new JLabel("Durata pauzei (secunde):"));
        sus.add(secunde);
        sus.add(porneste);
        sus.add(anuleaza);
        anuleaza.setEnabled(false);

        stare.setFont(stare.getFont().deriveFont(Font.BOLD, 18f));
        progres.setStringPainted(true);

        add(sus, BorderLayout.NORTH);
        add(stare, BorderLayout.CENTER);
        add(progres, BorderLayout.SOUTH);

        porneste.addActionListener(e -> pornestePauza());
        anuleaza.addActionListener(e -> anuleazaPauza());
    }

    private void pornestePauza() {
        int durata = (Integer) secunde.getValue();
        long start = System.currentTimeMillis();
        timer = new Timer("pauza", true);   // fir de executie nou, daemon

        // Actiunea principala: se executa O SINGURA DATA, dupa "durata" secunde
        TimerTask sfarsit = new TimerTask() {
            @Override
            public void run() {
                Toolkit.getDefaultToolkit().beep();
                jurnal.accept("Pauza: au trecut " + durata + " s - pauza s-a terminat!");
                SwingUtilities.invokeLater(() -> {
                    stare.setText("Pauza s-a terminat! Inapoi la lucru.");
                    progres.setValue(100);
                    porneste.setEnabled(true);
                    anuleaza.setEnabled(false);
                });
                timer.cancel();              // opreste si numaratoarea
            }
        };

        // Actiune auxiliara: actualizeaza interfata la fiecare secunda
        TimerTask numaratoare = new TimerTask() {
            @Override
            public void run() {
                long trecut = (System.currentTimeMillis() - start) / 1000;
                long ramas = Math.max(0, durata - trecut);
                int procent = (int) (100 * trecut / durata);
                SwingUtilities.invokeLater(() -> {
                    stare.setText("Mai sunt " + ramas + " s din pauza...");
                    progres.setValue(Math.min(procent, 100));
                });
            }
        };

        timer.schedule(sfarsit, durata * 1000L);
        timer.schedule(numaratoare, 0, 1000);

        porneste.setEnabled(false);
        anuleaza.setEnabled(true);
        jurnal.accept("Pauza: am planificat alarma peste " + durata + " s (schedule(task, delay)).");
    }

    private void anuleazaPauza() {
        if (timer != null) {
            timer.cancel();                  // oprire fortata
        }
        stare.setText("Pauza a fost anulata.");
        progres.setValue(0);
        porneste.setEnabled(true);
        anuleaza.setEnabled(false);
        jurnal.accept("Pauza: timerul a fost oprit fortat cu cancel().");
    }
}
