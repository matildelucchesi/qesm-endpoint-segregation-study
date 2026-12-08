package it.qesm.model;

/** Identifica lo studio nei titoli dei grafici e nei file esportati. */
public enum ExperimentType {
    REPLICAS("Effetto del numero di repliche", "repliche"),
    CAPACITY("Effetto della capacita per replica", "capacita"),
    ARRIVAL_RATE("Effetto del tasso di arrivo", "tasso-arrivo"),
    SERVICE_RATE("Effetto del tasso di servizio", "tasso-servizio"),
    SINGLE_CONFIGURATION("Analisi di una singola configurazione", "configurazione"),
    THROUGHPUT_LOAD("Pool condiviso: carico crescente (basso, medio, alto)", "throughput-carico"),
    THROUGHPUT_MIX("Pool condiviso: mix a parita di carico totale", "throughput-mix"),
    SEGREGATION("Pool condiviso contro endpoint segregati", "segregazione"),
    SEGREGATED_SCENARIOS("Endpoint segregati: repliche divise fra E1 ed E2", "segregato");
    
    private final String title;
    private final String fileLabel;

    ExperimentType(String title, String fileLabel) {
        this.title = title;
        this.fileLabel = fileLabel;
    }

    public String title() {
        return title;
    }

    public String fileLabel() {
        return fileLabel;
    }
}
