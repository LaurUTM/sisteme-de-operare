import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;

public class TimerMain extends JFrame {

    private static final SimpleDateFormat ORA = new SimpleDateFormat("HH:mm:ss");

    private final JTextArea jurnal = new JTextArea(8, 60);
    private final JLabel ceas = new JLabel();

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

        timerCeas.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                String text = "ORA CURENTA: " + ORA.format(new Date());
                SwingUtilities.invokeLater(() -> ceas.setText(text));
            }
        }, 0, 1000);

        scrieInJurnal("Aplicatia a pornit. Ceasul este actualizat la fiecare secunda.");
    }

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
