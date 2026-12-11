package it.qesm.model;

import java.awt.Color;

/** Che cosa misura una reward: nome, colore e unita nei grafici. Le espressioni sono in {@link Reward}. */
public enum RewardKind {
    REJECTION("Tasso di rifiuto", "rifiuto", Color.RED),
    REJECTION1("Tasso di rifiuto E1", "rifiuto E1", new Color(255, 138, 0)),
    REJECTION2("Tasso di rifiuto E2", "rifiuto E2", new Color(15, 122, 53)),
    IDLE("Repliche inattive", "inattive", Color.BLUE),
    THROUGHPUT1("Throughput E1", "throughput E1", new Color(255, 138, 0)),
    THROUGHPUT2("Throughput E2", "throughput E2", new Color(15, 122, 53)),
    BUSY1("Repliche occupate da E1", "occupate E1", new Color(196, 98, 0)),
    BUSY2("Repliche occupate da E2", "occupate E2", new Color(90, 170, 110));

    public static final String THROUGHPUT_UNIT = "Richieste servite / unita di tempo";

    private final String label;
    private final String shortLabel;
    private final Color color;

    RewardKind(String label, String shortLabel, Color color) {
        this.label = label;
        this.shortLabel = shortLabel;
        this.color = color;
    }

    public static RewardKind throughput(int endpoint) {
        return endpoint == 1 ? THROUGHPUT1 : THROUGHPUT2;
    }

    /** Rifiuto di un solo endpoint nel pool condiviso. */
    public static RewardKind rejection(int endpoint) {
        return endpoint == 1 ? REJECTION1 : REJECTION2;
    }

    public static RewardKind busy(int endpoint) {
        return endpoint == 1 ? BUSY1 : BUSY2;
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

    public Color color() {
        return color;
    }
}
