import java.util.Timer;
import java.util.TimerTask;

/**
 * LAB 1 - Timer-ul.
 * "Ceasul paznicului", ca in lab 1 are 2 feluri de sarcini:
 *   - repetitiva (scheduleAtFixedRate): schimbarea utilizatorului si parolei la fiecare N secunde
 *   - o singura data (schedule): sfarsitul blocarii de 30 s dupa o parola gresita
 * Foloseste java.util.Timer, care ruleaza sarcina pe un fir de executie (thread) separat.
 */
public class Ceas {

    private final Timer timer = new Timer("ceas-paznic", true); // true = thread daemon (se opreste odata cu programul)
    private final int intervalSec;
    private volatile long urmatoareaRulare; // momentul (ms) cand va porni urmatoarea verificare
    private volatile int numarRulari = 0;   // de cate ori a rulat sarcina

    public Ceas(int intervalSec) {
        this.intervalSec = intervalSec;
    }

    /** Porneste sarcina imediat, apoi o repeta la fiecare intervalSec secunde. */
    public void porneste(Runnable sarcina) {
        TimerTask task = new TimerTask() {
            @Override
            public void run() {
                numarRulari++;
                urmatoareaRulare = System.currentTimeMillis() + intervalSec * 1000L;
                sarcina.run();
            }
        };
        // scheduleAtFixedRate: intarziere 0 ms, perioada intervalSec secunde
        timer.scheduleAtFixedRate(task, 0, intervalSec * 1000L);
    }

    /**
     * Ruleaza o sarcina O SINGURA DATA, dupa "sec" secunde (timer.schedule, fara perioada).
     * Folosit pentru sfarsitul blocarii de 30 s dupa o parola gresita.
     */
    public void oDataDupa(int sec, Runnable sarcina) {   // ce sa faca dupa cate secunde
    timer.schedule(new TimerTask() {                 // programează o sarcină nouă în timer
        @Override                                    // rescriem metoda run() din TimerTask
        public void run() { sarcina.run(); }         // execută sarcina cand se duce timpul
    }, sec * 1000L);
}    

    /** Cate secunde au mai ramas pana la urmatoarea schimbare. */
    public long secundeRamase() {
        return Math.max(0, (urmatoareaRulare - System.currentTimeMillis() + 999) / 1000);
    }

    public int getNumarRulari() { return numarRulari; }
    public int getIntervalSec() { return intervalSec; }
}
