package it.qesm.model;

import java.awt.Color;
import java.util.List;

/**
 * Curve dei tre pannelli del transiente negli studi di throughput: rifiuto, repliche occupate
 * e throughput, ciascuno con E1 ed E2 e, per rifiuto e throughput, il totale. I colori sono
 * gli stessi in tutti i pannelli: E1 arancio, E2 verde, totale viola.
 */
public record ThroughputCurves(List<Curve> rejection, List<Curve> busy, List<Curve> throughput) {
    public static final Color TOTAL = new Color(128, 0, 160);
    private static final Color E1 = RewardKind.THROUGHPUT1.color();
    private static final Color E2 = RewardKind.THROUGHPUT2.color();

    /** Pool condiviso: una sola rete con le reward di entrambi gli endpoint. */
    public static ThroughputCurves shared(Analysis analysis) {
        return of(analysis.curve(RewardKind.REJECTION1), analysis.curve(RewardKind.REJECTION2),
                analysis.curve(RewardKind.BUSY1), analysis.curve(RewardKind.BUSY2),
                analysis.curve(RewardKind.THROUGHPUT1), analysis.curve(RewardKind.THROUGHPUT2));
    }

    /** Endpoint segregati: due reti indipendenti, ciascuna con il proprio rifiuto. */
    public static ThroughputCurves segregated(Analysis e1, Analysis e2) {
        return of(e1.curve(RewardKind.REJECTION), e2.curve(RewardKind.REJECTION),
                e1.curve(RewardKind.BUSY1), e2.curve(RewardKind.BUSY2),
                e1.curve(RewardKind.THROUGHPUT1), e2.curve(RewardKind.THROUGHPUT2));
    }

    private static ThroughputCurves of(Curve rejection1, Curve rejection2, Curve busy1, Curve busy2,
            Curve x1, Curve x2) {
        return new ThroughputCurves(
                List.of(named(rejection1, "Rifiuto E1", "rifiuto E1", E1),
                        named(rejection2, "Rifiuto E2", "rifiuto E2", E2),
                        rejection1.plus(rejection2, "Rifiuto totale", "rifiuto totale", TOTAL)),
                List.of(named(busy1, "Occupate da E1", "occupate da E1", E1),
                        named(busy2, "Occupate da E2", "occupate da E2", E2)),
                List.of(named(x1, "Throughput E1", "throughput E1", E1),
                        named(x2, "Throughput E2", "throughput E2", E2),
                        x1.plus(x2, "Throughput totale", "throughput totale", TOTAL)));
    }

    private static Curve named(Curve curve, String label, String shortLabel, Color color) {
        return new Curve(label, shortLabel, color, curve.throughput(), curve.values(), curve.regime());
    }

    /** Valore piu' alto fra le curve di rifiuto e i loro regimi: serve a fissare la scala. */
    public double rejectionMax() {
        return max(rejection);
    }

    public double throughputMax() {
        return max(throughput);
    }

    private static double max(List<Curve> curves) {
        double max = 0;
        for (var curve : curves) {
            max = Math.max(max, curve.regime());
            for (double value : curve.values()) {
                max = Math.max(max, value);
            }
        }
        return max;
    }
}
