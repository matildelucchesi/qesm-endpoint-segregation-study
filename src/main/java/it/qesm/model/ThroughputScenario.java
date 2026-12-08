package it.qesm.model;

import java.util.List;

public record ThroughputScenario(String name,
                                 int arrivalRate1, int serviceRate1,
                                 int arrivalRate2, int serviceRate2) {

    /** Esperimento 1: carico crescente (ρ = 0.5, 1, 5). */
    public static final List<ThroughputScenario> LOAD_CASES = List.of(
            new ThroughputScenario("Basso",      1, 100, 2, 200),
            new ThroughputScenario("Medio",      2, 100, 3, 150),
            new ThroughputScenario("Alto",       3,  25, 4,  50));

    /** Esperimento 2: mix diverso a parità di carico (ρ = 5). */
    public static final List<ThroughputScenario> MIX_CASES = List.of(
            new ThroughputScenario("Prevale E1", 4, 25, 2, 50),
            new ThroughputScenario("Intermedio", 3, 25, 4, 50),
            new ThroughputScenario("Prevale E2", 2, 25, 6, 50));

    /** Carico offerto per replica: rho = (lambda1/mu1 + lambda2/mu2) / repliche (SR in centesimi). */
    public double rho(int replicas) {
        return (arrivalRate1 * 100.0 / serviceRate1 + arrivalRate2 * 100.0 / serviceRate2) / replicas;
    }
}
