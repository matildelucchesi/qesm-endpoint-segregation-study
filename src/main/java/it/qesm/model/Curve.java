package it.qesm.model;

import java.awt.Color;

/**
 * Una curva del transiente: valori campionati a passo costante e valore a regime.
 * Le curve con {@code throughput} vanno nel grafico del throughput, le altre nel primo.
 */
public record Curve(String label, String shortLabel, Color color, boolean throughput,
        double[] values, double regime) {

    static Curve of(RewardKind kind, double[] values, double regime) {
        return new Curve(kind.label(), kind.shortLabel(), kind.color(), kind.isThroughput(), values, regime);
    }

    /** Somma campione per campione di due curve con lo stesso passo (es. E1 + E2). */
    public Curve plus(Curve other, String label, String shortLabel, Color color) {
        int samples = Math.min(values.length, other.values.length);
        double[] sum = new double[samples];
        for (int i = 0; i < samples; i++) {
            sum[i] = values[i] + other.values[i];
        }
        return new Curve(label, shortLabel, color, throughput, sum, regime + other.regime);
    }
}
