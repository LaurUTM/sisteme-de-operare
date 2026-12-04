import java.util.*;

public class Algoritmi {

    static int primulPotrivit(int[] zone, int marime) {
        for (int j = 0; j < zone.length; j++) {
            if (zone[j] >= marime) {
                return j;
            }
        }
        return -1;
    }

    static int celMaiPotrivit(int[] zone, int marime) {
        int ales = -1;
        for (int j = 0; j < zone.length; j++) {
            if (zone[j] >= marime && (ales == -1 || zone[j] < zone[ales])) {
                ales = j;
            }
        }
        return ales;
    }

    static int urmatorulPotrivit(int[] zone, int marime, int start) {
        for (int t = 0; t < zone.length; t++) {
            int j = (start + t) % zone.length;
            if (zone[j] >= marime) {
                return j;
            }
        }
        return -1;
    }

    static int celMaiNepotrivit(int[] zone, int marime) {
        int maxim = 0;
        for (int j = 1; j < zone.length; j++) {
            if (zone[j] > zone[maxim]) {
                maxim = j;
            }
        }
        if (zone[maxim] >= marime) {
            return maxim;
        }
        return -1;
    }

    static List<Pas> repartizeaza(int alg, int[] zoneInitiale, int[] procese) {
        List<Pas> pasi = new ArrayList<>();
        int[] zone = zoneInitiale.clone();
        int indicator = 0;

        for (int i = 0; i < procese.length; i++) {
            int[] inainte = zone.clone();
            int start = indicator;
            int ales;
            if (alg == 1)
                ales = primulPotrivit(zone, procese[i]);
            else if (alg == 2)
                ales = celMaiPotrivit(zone, procese[i]);
            else if (alg == 3)
                ales = urmatorulPotrivit(zone, procese[i], indicator);
            else
                ales = celMaiNepotrivit(zone, procese[i]);

            int verificari = zone.length;
            if (ales != -1 && alg == 1) {
                verificari = ales + 1;
            }
            if (ales != -1 && alg == 3) {
                verificari = (ales - start + zone.length) % zone.length + 1;
            }

            if (ales != -1) {
                zone[ales] = zone[ales] - procese[i];
                if (alg == 3) {
                    indicator = ales;
                }
            }
            pasi.add(new Pas(i, procese[i], inainte, zone.clone(), ales, start, verificari));
        }
        return pasi;
    }
}