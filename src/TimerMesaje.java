import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Consumer;

/**
 * TIMERUL 2 - reactioneaza LA UN ANUMIT MOMENT (ora exacta).
 *
 * Utilizatorul alege o ora (HH:mm:ss) si un text, apoi apasa "Programeaza".
 * Fiecare mesaj este un obiect al clasei interne MesajProgramat (extends
 * TimerTask) si este planificat cu timer.schedule(mesaj, Date). Daca ora a
 * trecut deja astazi, mesajul se muta pe a doua zi.
 * Un singur obiect Timer (un singur fir de executie) gestioneaza toate
 * mesajele; un mesaj poate fi anulat individual, iar purge() curata coada.
 */
public class TimerMesaje extends JPanel {

    private static final SimpleDateFormat FORMAT = new SimpleDateFormat("HH:mm:ss");

    private final Consumer<String> jurnal;
    private final Timer timer = new Timer("mesaje", true);
    private final JSpinner ora = new JSpinner(new SpinnerDateModel());
    private final JTextField text = new JTextField("Incepe ora de Sisteme de operare", 22);
    private final DefaultListModel<MesajProgramat> model = new DefaultListModel<>();
    private final JList<MesajProgramat> lista = new JList<>(model);

    /** Actiunea planificata: afiseaza mesajul la momentul ales. */
    private class MesajProgramat extends TimerTask {
        final String continut;
        final Date moment;
        String stareMesaj = "in asteptare";

        MesajProgramat(String continut, Date moment) {
            this.continut = continut;
            this.moment = moment;
        }

        @Override
        public void run() {
            stareMesaj = "afisat la " + FORMAT.format(new Date());
            Toolkit.getDefaultToolkit().beep();
            jurnal.accept("Mesaj programat pentru " + FORMAT.format(moment) + ": " + continut);
            SwingUtilities.invokeLater(() -> {
                lista.repaint();
                JOptionPane.showMessageDialog(TimerMesaje.this, continut,
                        "Mesaj de la " + FORMAT.format(moment), JOptionPane.INFORMATION_MESSAGE);
            });
        }

        @Override
        public String toString() {
            return FORMAT.format(moment) + "  -  " + continut + "  [" + stareMesaj + "]";
        }
    }

    public TimerMesaje(Consumer<String> jurnal) {
        this.jurnal = jurnal;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // ora propusa implicit: peste 30 de secunde
        ora.setEditor(new JSpinner.DateEditor(ora, "HH:mm:ss"));
        ora.setValue(new Date(System.currentTimeMillis() + 30_000));

        JButton programeaza = new JButton("Programeaza");
        JButton anuleaza = new JButton("Anuleaza mesajul selectat");

        JPanel sus = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sus.add(new JLabel("Ora:"));
        sus.add(ora);
        sus.add(new JLabel("Mesaj:"));
        sus.add(text);
        sus.add(programeaza);

        lista.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        add(sus, BorderLayout.NORTH);
        add(new JScrollPane(lista), BorderLayout.CENTER);
        add(anuleaza, BorderLayout.SOUTH);

        programeaza.addActionListener(e -> programeazaMesaj());
        anuleaza.addActionListener(e -> anuleazaMesaj());
    }

    private void programeazaMesaj() {
        // Construim momentul exact (data de azi + ora aleasa) cu Calendar
        Calendar ales = Calendar.getInstance();
        ales.setTime((Date) ora.getValue());
        Calendar moment = Calendar.getInstance();
        moment.set(Calendar.HOUR_OF_DAY, ales.get(Calendar.HOUR_OF_DAY));
        moment.set(Calendar.MINUTE, ales.get(Calendar.MINUTE));
        moment.set(Calendar.SECOND, ales.get(Calendar.SECOND));
        moment.set(Calendar.MILLISECOND, 0);
        if (moment.getTime().before(new Date())) {
            moment.add(Calendar.DAY_OF_MONTH, 1);   // ora a trecut -> maine
        }

        MesajProgramat mesaj = new MesajProgramat(text.getText(), moment.getTime());
        timer.schedule(mesaj, mesaj.moment);         // schedule(task, Date)
        model.addElement(mesaj);
        jurnal.accept("Mesaje: am programat \"" + mesaj.continut + "\" la "
                + FORMAT.format(mesaj.moment) + " (schedule(task, Date)).");
    }

    private void anuleazaMesaj() {
        MesajProgramat mesaj = lista.getSelectedValue();
        if (mesaj == null) {
            return;
        }
        if (mesaj.cancel()) {                         // anuleaza doar acest mesaj
            mesaj.stareMesaj = "anulat";
            int scoase = timer.purge();               // scoate din coada actiunile anulate
            jurnal.accept("Mesaje: mesajul de la " + FORMAT.format(mesaj.moment)
                    + " a fost anulat; purge() a scos " + scoase + " actiune(i) din coada.");
            lista.repaint();
        }
    }
}
