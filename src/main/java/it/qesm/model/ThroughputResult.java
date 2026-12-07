package it.qesm.model;

/**
 * Valori a regime di uno scenario di throughput.
 * busy1 e busy2 sono le repliche occupate in media da ciascun endpoint (X_i / mu_i).
 */
public record ThroughputResult(ThroughputScenario scenario, int replicas,
                               double rejectionProbability, double x1, double x2,
                               double busy1, double busy2, double idle) {

    public double rejected1() {
        return Math.max(0, scenario.arrivalRate1() - x1);
    }

    public double rejected2() {
        return Math.max(0, scenario.arrivalRate2() - x2);
    }

    public double rho() {
        return (scenario.arrivalRate1() * 100.0 / scenario.serviceRate1()
                + scenario.arrivalRate2() * 100.0 / scenario.serviceRate2()) / replicas;
    }
}
