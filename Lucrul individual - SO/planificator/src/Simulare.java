import java.util.*;

public class Simulare {
    int alg;
    int[] zone;
    int[] procese;
    List<Pas> pasi;
    volatile int pas = 0;
    int ultimulPas;
    volatile boolean automat = false;
    Timer timer;

    Simulare(int alg, int[] zone, int[] procese) {
        this.alg = alg;
        this.zone = zone;
        this.procese = procese;
        this.pasi = Algoritmi.repartizeaza(alg, zone, procese);
        this.ultimulPas = procese.length + 1;
    }

    synchronized void urmator() {
        if (pas < ultimulPas) {
            pas = pas + 1;
        }
    }

    synchronized void inapoi() {
        if (pas > 0) {
            pas = pas - 1;
        }
    }

    synchronized void inceput() {
        pas = 0;
    }

    synchronized void pornesteTimer(int milisecunde) {
        opresteTimer();
        if (pas >= ultimulPas) {
            pas = 0;
        }
        automat = true;
        timer = new Timer();
        TimerTask tic = new TimerTask() {
            public void run() {
                urmator();
                System.out.println("Timer: pasul " + pas + " din " + ultimulPas);
                if (pas >= ultimulPas) {
                    opresteTimer();
                    System.out.println("Timer oprit: toate procesele au fost repartizate.");
                }
            }
        };
        timer.scheduleAtFixedRate(tic, milisecunde, milisecunde);
    }

    synchronized void opresteTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        automat = false;
    }
}