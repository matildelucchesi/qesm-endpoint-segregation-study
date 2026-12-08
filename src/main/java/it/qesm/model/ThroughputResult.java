package it.qesm.model;

/**
 * Valori a regime di uno scenario di throughput. {@code label} e' il nome della barra nel
 * grafico di confronto (lo scenario, oppure l'assetto: condiviso o divisione segregata).
 * busy1 e busy2 sono le repliche occupate in media da ciascun endpoint.
 */
public record ThroughputResult(String label, ThroughputScenario scenario, int replicas,
                               double rejectionProbability, double x1, double x2,
                               double busy1, double busy2, double idle) {

    public ThroughputResult withLabel(String newLabel) {
        return new ThroughputResult(newLabel, scenario, replicas, rejectionProbability,
                x1, x2, busy1, busy2, idle);
    }

    public double rejected1() {
        return Math.max(0, scenario.arrivalRate1() - x1);
    }

    public double rejected2() {
        return Math.max(0, scenario.arrivalRate2() - x2);
    }

    public double rho() {
        return scenario.rho(replicas);
    }
}
