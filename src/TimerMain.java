import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Laboratorul nr. 1 - Planificarea activitatii proceselor utilizand Timer-ul.
 * Echipa 12, ramura grupa-12. Autor: Diordiev Stanislav, gr. IA-251.
 *
 * Fereastra principala a aplicatiei. Contine:
 *  - trei file, cate una pentru fiecare mod de reactie cerut in sarcina:
 *      1. TimerPauza   - reactioneaza dupa un anumit INTERVAL de timp;
 *      2. TimerMesaje  - reactioneaza la un anumit MOMENT (ora exacta);
 *      3. TimerMonitor - reactioneaza cu o PERIOADA indicata;
 *  - un ceas in bara de jos (inca un timer, actualizat la fiecare secunda);
 *  - un jurnal comun in care fiecare timer scrie ce a facut.
 */
public class TimerMain extends JFrame {

    private static final SimpleDateFormat ORA = new SimpleDateFormat("HH:mm:ss");

    private final JTextArea jurnal = new JTextArea(8, 60);
    private final JLabel ceas = new JLabel();
    // Timer-ul ceasului: fir de executie separat, daemon (nu blocheaza inchiderea)
    private final Timer timerCeas = new Timer("ceas", true);

    public TimerMain() {
        super("Planificator cu timere - echipa 12");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTabbedPane file = new JTabbedPane();
        file.addTab("1. Pauza (interval)", new TimerPauza(this::scrieInJurnal));
        file.addTab("2. Mesaje (la o ora)", new TimerMesaje(this::scrieInJurnal));
        file.addTab("3. Monitor (perioada)", new TimerMonitor(this::scrieInJurnal));

        jurnal.setEditable(false);
        jurnal.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane panouJurnal = new JScrollPane(jurnal);
        panouJurnal.setBorder(BorderFactory.createTitledBorder("Jurnalul timerelor"));

        ceas.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JPanel jos = new JPanel(new BorderLayout());
        jos.add(panouJurnal, BorderLayout.CENTER);
        jos.add(ceas, BorderLayout.SOUTH);

        getContentPane().add(file, BorderLayout.CENTER);
        getContentPane().add(jos, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);

        // Timerul ceasului: scheduleAtFixedRate, prima executie imediat, apoi la 1000 ms
        timerCeas.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                String text = "Ora curenta: " + ORA.format(new Date());
                SwingUtilities.invokeLater(() -> ceas.setText(text));
            }
        }, 0, 1000);

        scrieInJurnal("Aplicatia a pornit. Ceasul este actualizat la fiecare secunda.");
    }

    /** Adauga un mesaj in jurnal; poate fi apelata din orice fir de executie. */
    public void scrieInJurnal(String mesaj) {
        String linie = "[" + ORA.format(new Date()) + "] " + mesaj;
        System.out.println(linie);
        SwingUtilities.invokeLater(() -> {
            jurnal.append(linie + "\n");
            jurnal.setCaretPosition(jurnal.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TimerMain().setVisible(true));
    }
}
