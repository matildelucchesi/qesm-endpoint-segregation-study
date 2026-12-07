package it.qesm.model;

import java.awt.Color;

/** Riconosce una reward dalla sua espressione e ne fissa nome, colore e unita nei grafici. */
public enum RewardKind {
    REJECTION("Tasso di rifiuto", "rifiuto", "Richieste / unita di tempo", Color.RED),
    IDLE("Repliche inattive", "inattive", "Numero medio di repliche", Color.BLUE),
    THROUGHPUT1("Throughput E1", "throughput E1", "Richieste servite / unita di tempo", new Color(255, 138, 0)),
    THROUGHPUT2("Throughput E2", "throughput E2", "Richieste servite / unita di tempo", new Color(15, 122, 53));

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

    /** Le espressioni sono quelle di {@link Reward}: solo il throughput contiene ServiceRate. */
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
        return IDLE;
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
