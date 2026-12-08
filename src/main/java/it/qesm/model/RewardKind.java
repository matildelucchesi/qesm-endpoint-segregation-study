package it.qesm.model;

import java.awt.Color;

/** Riconosce una reward dalla sua espressione e ne fissa nome, colore e unita nei grafici. */
public enum RewardKind {
    REJECTION("Tasso di rifiuto", "rifiuto", "Richieste / unita di tempo", Color.RED),
    IDLE("Repliche inattive", "inattive", "Numero medio di repliche", Color.BLUE),
    THROUGHPUT1("Throughput E1", "throughput E1", "Richieste servite / unita di tempo", new Color(255, 138, 0)),
    THROUGHPUT2("Throughput E2", "throughput E2", "Richieste servite / unita di tempo", new Color(15, 122, 53)),
    BUSY1("Repliche occupate da E1", "occupate E1", "Numero medio di repliche", new Color(196, 98, 0)),
    BUSY2("Repliche occupate da E2", "occupate E2", "Numero medio di repliche", new Color(90, 170, 110));

    private final String label;
    private final String shortLabel;
    private final String unit;
    private final Color color;

    RewardKind(String label, String shortLabel, String unit, Color color) {
        this.label = label;
        this.shortLabel = shortLabel;
        this.unit = unit;
        this.color = color;
    }

    /**
     * Le espressioni sono quelle di {@link Reward}: solo il throughput contiene ServiceRate,
     * solo le repliche occupate iniziano con min(Replicas senza ServiceRate.
     */
    public static RewardKind of(Object reward) {
        String expression = reward.toString();
        if (expression.contains("Pool==0")) {
            return REJECTION;
        }
        if (expression.contains("ServiceRate1")) {
            return THROUGHPUT1;
        }
        if (expression.contains("ServiceRate2")) {
            return THROUGHPUT2;
        }
        if (expression.startsWith("min(Replicas")) {
            boolean second = expression.contains("*AtService2/")
                    || expression.replace(" ", "").equals("min(Replicas,AtService2)");
            return second ? BUSY2 : BUSY1;
        }
        return IDLE;
    }

    public boolean isBusy() {
        return this == BUSY1 || this == BUSY2;
    }

    public boolean isThroughput() {
        return this == THROUGHPUT1 || this == THROUGHPUT2;
    }

    public String label() {
        return label;
    }

    public String shortLabel() {
        return shortLabel;
    }

    public String unit() {
        return unit;
    }

    public Color color() {
        return color;
    }
}
