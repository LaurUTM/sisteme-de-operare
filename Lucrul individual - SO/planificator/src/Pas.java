public class Pas {
    int proces;
    int marime;
    int[] inainte;
    int[] dupa;
    int zonaAleasa;
    int startCautare;
    int verificari;

    Pas(int proces, int marime, int[] inainte, int[] dupa, int zonaAleasa, int startCautare, int verificari) {
        this.proces = proces;
        this.marime = marime;
        this.inainte = inainte;
        this.dupa = dupa;
        this.zonaAleasa = zonaAleasa;
        this.startCautare = startCautare;
        this.verificari = verificari;
    }

    String json() {
        return "{\"proces\":" + proces + ",\"marime\":" + marime
                + ",\"inainte\":" + lista(inainte) + ",\"dupa\":" + lista(dupa)
                + ",\"zonaAleasa\":" + zonaAleasa + ",\"startCautare\":" + startCautare
                + ",\"verificari\":" + verificari + "}";
    }

    static String lista(int[] valori) {
        StringBuilder text = new StringBuilder("[");
        for (int i = 0; i < valori.length; i++) {
            if (i > 0) {
                text.append(",");
            }
            text.append(valori[i]);
        }
        return text.append("]").toString();
    }
}