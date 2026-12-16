package lab5;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class BatterySaverMonitor {
    private static final int LIMIT = 78;
    private static final int LOW_BRIGHTNESS = 30;
    private static final String SAVER_NAME = "Java Lab 5 - Battery Saver";
    private static final String BALANCED_PLAN = "381b4222-f694-41f0-9685-ff5bb260df2e";
    private static final File LOG = new File("logs/battery-monitor.log");
    private static final Map<Integer, String> oldPriorities = new HashMap<Integer, String>();
    private static String oldPlan;
    private static Integer oldBrightness;
    private static boolean savingMode;
    private static boolean createdSaverPlan;
    private static boolean stopping;
    private static ScheduledExecutorService monitor;
    private static JLabel statusLabel;

    public static void main(String[] args) throws Exception {
        if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")) {
            System.out.println("Această implementare folosește powercfg și WMI și este destinată Windows 11.");
            return;
        }

        SwingUtilities.invokeLater(new Runnable() {
            public void run() { showWindow(); }
        });
    }

    private static void showWindow() {
        String details = "Monitorizare baterie Windows 11\n\n"
                + "La " + LIMIT + "% sau mai puțin, programul poate crea/activa un plan de economisire,"
                + " seta luminozitatea la " + LOW_BRIGHTNESS + "% și limita procesele configurate.\n"
                + "Peste " + LIMIT + "% încearcă să restaureze setările memorate.\n\n"
                + "Jurnal: " + LOG.getAbsolutePath() + "\n"
                + "Continui?";
        int answer = JOptionPane.showConfirmDialog(null, details, "Laborator 5 - Sarcina 18",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;

        final JFrame frame = new JFrame("Monitor baterie - Sarcina 18");
        statusLabel = new JLabel("Se citește bateria...", JLabel.CENTER);
        JButton stopButton = new JButton("Oprește monitorizarea și restaurează setările");
        stopButton.addActionListener(e -> { stopMonitoring(); frame.dispose(); });
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.add(statusLabel, BorderLayout.CENTER);
        panel.add(stopButton, BorderLayout.SOUTH);
        frame.add(panel);
        frame.setSize(560, 150);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { stopMonitoring(); frame.dispose(); }
        });
        frame.setVisible(true);

        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            public void run() { restoreSettings(-1); }
        }));
        writeLog("Program pornit; prag=" + LIMIT + "%");
        monitor = Executors.newSingleThreadScheduledExecutor();
        monitor.scheduleAtFixedRate(new Runnable() {
            public void run() { checkBattery(); }
        }, 0, 30, TimeUnit.SECONDS);
    }

    private static void checkBattery() {
        Integer level = readBatteryLevel();
        if (level == null) {
            writeLog("Nu s-a putut citi bateria. Dispozitivul poate să nu aibă baterie sau WMI nu este disponibil.");
            setStatus("Nivel baterie indisponibil. Se va reîncerca în 30 secunde.");
        } else {
            setStatus("Nivel baterie: " + level + "%  |  Prag economisire: " + LIMIT + "%");
            writeLog("Nivel baterie: " + level + "%");
            if (level <= LIMIT && !savingMode) applySavingMode(level);
            else if (level > LIMIT && savingMode) restoreSettings(level);
        }
    }

    private static void setStatus(final String text) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() { if (statusLabel != null) statusLabel.setText(text); }
        });
    }

    private static synchronized void stopMonitoring() {
        if (stopping) return;
        stopping = true;
        if (monitor != null) monitor.shutdownNow();
        restoreSettings(-1);
        writeLog("Monitorizarea a fost oprită de utilizator.");
    }

    private static void applySavingMode(int level) {
        oldPlan = queryActivePlan();
        oldBrightness = queryBrightness();
        savingMode = true;
        writeLog("Baterie " + level + "%; activez modul de economisire.");

        if (oldPlan == null) {
            writeLog("Nu am putut citi planul de alimentare curent.");
        } else {
            String saverPlan = findSaverPlan();
            if (saverPlan == null) saverPlan = createSaverPlan();
            if (saverPlan != null && runCommand("powercfg", "/setactive", saverPlan) == 0) {
                writeLog("Plan de economisire activat: " + SAVER_NAME + ".");
            } else {
                writeLog("Nu am putut activa planul de economisire. Este posibil ca Windows să refuze modificarea planului.");
            }
        }

        if (oldBrightness == null) {
            writeLog("Reglarea luminozității nu este expusă de ecran/driver; am omis-o.");
        } else if (setBrightness(LOW_BRIGHTNESS)) {
            writeLog("Luminozitate setată la " + LOW_BRIGHTNESS + "% (valoare inițială " + oldBrightness + "%).");
        } else {
            writeLog("Windows nu a permis schimbarea luminozității.");
        }

        lowerSelectedProcesses();
        notifyUser("Bateria este la " + level + "%", "Modul de economisire a fost aplicat unde este disponibil.");
    }

    private static void restoreSettings(int level) {
        if (!savingMode) return;
        writeLog("Baterie " + (level < 0 ? "necunoscută la oprire" : level + "%") + "; restaurez setările memorate.");
        boolean originalPlanRestored = oldPlan != null && runCommand("powercfg", "/setactive", oldPlan) == 0;
        if (oldBrightness != null) setBrightness(oldBrightness.intValue());
        restorePriorities();
        savingMode = false;
        if (createdSaverPlan && originalPlanRestored) {
            String saverPlan = findSaverPlan();
            if (saverPlan != null && runCommand("powercfg", "/delete", saverPlan) == 0) {
                createdSaverPlan = false;
                writeLog("Profilul temporar de economisire a fost eliminat.");
            } else {
                writeLog("Profilul temporar a rămas instalat; planul original nu a putut fi restaurat sau ștergerea a eșuat.");
            }
        }
        if (level >= 0) notifyUser("Modul de economisire încheiat", "Setările memorate au fost restaurate unde Windows a permis.");
        writeLog("Restaurare terminată.");
    }

    private static Integer readBatteryLevel() {
        String result = powerShell("$b = Get-CimInstance -ClassName Win32_Battery -ErrorAction SilentlyContinue | Select-Object -First 1; if ($null -eq $b) { $b = Get-WmiObject -Class Win32_Battery -ErrorAction SilentlyContinue | Select-Object -First 1 }; if ($null -eq $b) { 'NO_BATTERY' } else { $b.EstimatedChargeRemaining }");
        try {
            int value = Integer.parseInt(result.trim());
            return value >= 0 && value <= 100 ? Integer.valueOf(value) : null;
        } catch (Exception e) { return null; }
    }

    private static String queryActivePlan() {
        String output = commandOutput("powercfg", "/getactivescheme");
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}").matcher(output);
        return matcher.find() ? matcher.group() : null;
    }

    private static String findSaverPlan() {
        String output = commandOutput("powercfg", "/list");
        for (String line : output.split("\\r?\\n")) {
            if (line.toLowerCase(Locale.ROOT).contains(SAVER_NAME.toLowerCase(Locale.ROOT))) {
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}").matcher(line);
                if (matcher.find()) return matcher.group();
            }
        }
        return null;
    }

    private static String createSaverPlan() {
        String output = commandOutput("powercfg", "/duplicatescheme", BALANCED_PLAN);
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}").matcher(output);
        if (!matcher.find()) {
            writeLog("Nu am putut crea un profil de economisire din planul Echilibrat instalat.");
            return null;
        }
        String id = matcher.group();
        boolean ready = runCommand("powercfg", "/changename", id, SAVER_NAME) == 0
                && runCommand("powercfg", "/setdcvalueindex", id, "SUB_PROCESSOR", "PROCTHROTTLEMIN", "5") == 0
                && runCommand("powercfg", "/setdcvalueindex", id, "SUB_PROCESSOR", "PROCTHROTTLEMAX", "60") == 0;
        if (!ready) {
            runCommand("powercfg", "/delete", id);
            writeLog("Windows nu a permis configurarea profilului Power saver.");
            return null;
        }
        createdSaverPlan = true;
        writeLog("A fost creat un profil temporar de economisire (procesor maxim 60% pe baterie).");
        return id;
    }

    private static Integer queryBrightness() {
        String value = powerShell("$m = Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightness -ErrorAction SilentlyContinue | Select-Object -First 1; if ($null -eq $m) { $m = Get-WmiObject -Namespace root/WMI -Class WmiMonitorBrightness -ErrorAction SilentlyContinue | Select-Object -First 1 }; if ($null -eq $m) { 'UNSUPPORTED' } else { $m.CurrentBrightness }");
        try { return Integer.valueOf(Integer.parseInt(value.trim())); }
        catch (Exception e) { return null; }
    }

    private static boolean setBrightness(int value) {
        String script = "$ms = Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightnessMethods -ErrorAction SilentlyContinue; if ($ms) { $ms | ForEach-Object { Invoke-CimMethod -InputObject $_ -MethodName WmiSetBrightness -Arguments @{Timeout=1; Brightness=" + value + "} | Out-Null }; 'OK' } else { $ms = Get-WmiObject -Namespace root/WMI -Class WmiMonitorBrightnessMethods -ErrorAction SilentlyContinue; if ($ms) { $ms | ForEach-Object { Invoke-WmiMethod -InputObject $_ -Name WmiSetBrightness -ArgumentList 1," + value + " | Out-Null }; 'OK' } else { 'UNSUPPORTED' } }";
        return "OK".equalsIgnoreCase(powerShell(script).trim());
    }

    private static List<String> selectedProcesses() {
        List<String> names = new ArrayList<String>();
        try {
            for (String line : Files.readAllLines(Paths.get("background-processes.txt"), StandardCharsets.UTF_8)) {
                String name = line.trim();
                if (!name.isEmpty() && !name.startsWith("#") && name.matches("[A-Za-z0-9_.-]+")) names.add(name);
                else if (!name.isEmpty() && !name.startsWith("#")) writeLog("Nume proces ignorat (caractere nepermise): " + name);
            }
        } catch (Exception e) { writeLog("Nu am putut citi background-processes.txt: " + e.getMessage()); }
        return names;
    }

    private static void lowerSelectedProcesses() {
        for (String name : selectedProcesses()) {
            String output = powerShell("Get-Process -Name '" + name + "' -ErrorAction SilentlyContinue | ForEach-Object { Write-Output ($_.Id.ToString() + '|' + $_.PriorityClass.ToString()) }");
            for (String row : output.split("\\r?\\n")) {
                String[] parts = row.trim().split("\\|", 2);
                if (parts.length != 2) continue;
                try {
                    int pid = Integer.parseInt(parts[0].trim());
                    if (!oldPriorities.containsKey(Integer.valueOf(pid))) oldPriorities.put(Integer.valueOf(pid), parts[1].trim());
                    powerShell("$p = Get-Process -Id " + pid + " -ErrorAction Stop; $p.PriorityClass = 'BelowNormal'; 'OK'");
                    writeLog("Prioritate BelowNormal setată pentru " + name + " (PID " + pid + ").");
                } catch (Exception e) { writeLog("Nu am putut ajusta un proces " + name + ": " + e.getMessage()); }
            }
        }
    }

    private static void restorePriorities() {
        for (Map.Entry<Integer, String> entry : oldPriorities.entrySet()) {
            powerShell("$p = Get-Process -Id " + entry.getKey() + " -ErrorAction SilentlyContinue; if ($p) { $p.PriorityClass = '" + entry.getValue() + "' }");
        }
        oldPriorities.clear();
    }

    private static String powerShell(String script) {
        return commandOutput("powershell.exe", "-WindowStyle", "Hidden", "-NoProfile", "-NonInteractive", "-Command", script);
    }

    private static String commandOutput(String... command) {
        StringBuilder output = new StringBuilder();
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) output.append(line).append('\n');
            process.waitFor();
        } catch (Exception e) { return ""; }
        return output.toString().trim();
    }

    private static int runCommand(String... command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            while (reader.readLine() != null) { /* golim ieșirea pentru a evita blocarea procesului */ }
            return process.waitFor();
        }
        catch (Exception e) { writeLog("Comandă eșuată: " + e.getMessage()); return -1; }
    }

    private static void notifyUser(final String title, final String message) {
        System.out.println("NOTIFICARE: " + title + " - " + message);
        try {
            SwingUtilities.invokeLater(new Runnable() {
                public void run() { JOptionPane.showMessageDialog(null, message, title, JOptionPane.INFORMATION_MESSAGE); }
            });
        } catch (Exception e) { writeLog("Fereastra notificării nu a putut fi afișată: " + e.getMessage()); }
    }

    private static void writeLog(String message) {
        try {
            File parent = LOG.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            FileWriter writer = new FileWriter(LOG, true);
            writer.write(time() + " | " + message + System.lineSeparator());
            writer.close();
        } catch (Exception e) { System.err.println("Nu am putut scrie jurnalul: " + e.getMessage()); }
    }

    private static String time() { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()); }
}
