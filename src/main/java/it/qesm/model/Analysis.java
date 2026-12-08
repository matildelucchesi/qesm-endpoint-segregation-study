package it.qesm.model;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.oristool.models.gspn.GSPNTransient;
import org.oristool.models.stpn.RewardRate;
import org.oristool.models.stpn.SteadyStateSolution;
import org.oristool.models.stpn.TransientSolution;
import org.oristool.models.stpn.steady.RegSteadyState;
import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;

/**
 * Transiente e regime di una rete, calcolati insieme da {@link #of}: per ogni reward la curva
 * nel tempo e il valore a regime. La marcatura iniziale resta per descrivere la configurazione.
 */
public record Analysis(EndpointType endpoint, Marking marking, Map<RewardKind, Curve> curves,
        double step, double timeLimit) {

    private static final double STEP = 0.1;
    private static final double TIME_LIMIT = 30.0;

    public static Analysis of(EndpointType endpoint, PetriNet net, Marking marking,
            Map<RewardKind, String> rewards) {
        String expressions = String.join(";", rewards.values());
        // Le reward restituite da Sirio si riconoscono dalla loro espressione.
        Map<String, RewardKind> kindOf = new HashMap<>();
        rewards.forEach((kind, expression) -> kindOf.put(expression, kind));

        System.out.println("[REGIME] Calcolo dei valori medi nel lungo periodo.");
        var steadyMarkings = RegSteadyState.builder().build().compute(net, marking);
        Map<RewardKind, Double> steady = new EnumMap<>(RewardKind.class);
        for (Map.Entry<RewardRate, BigDecimal> entry
                : SteadyStateSolution.computeRewards(steadyMarkings, expressions).getSteadyState().entrySet()) {
            steady.put(kindOf(kindOf, entry.getKey()), entry.getValue().doubleValue());
        }

        System.out.printf(Locale.ROOT, "[TRANSIENTE CTMC] Intervallo 0-%.0f, passo %.1f, errore Poisson 1e-9.%n",
                TIME_LIMIT, STEP);
        long started = System.nanoTime();
        var probabilities = GSPNTransient.builder()
                .timePoints(0.0, TIME_LIMIT, STEP).error(1e-9).build()
                .compute(net, marking);
        var solution = TransientSolution.fromArray(probabilities.second(), STEP,
                probabilities.first(), marking);
        System.out.printf("[TRANSIENTE CTMC] %d stati, calcolo completato in %.3f s.%n",
                probabilities.first().size(), (System.nanoTime() - started) / 1e9);
        var results = TransientSolution.computeRewards(false, solution, expressions);
        int regeneration = results.getRegenerations().indexOf(results.getInitialRegeneration());
        if (regeneration < 0) {
            throw new IllegalStateException("Rigenerazione iniziale mancante");
        }

        Map<RewardKind, Curve> curves = new EnumMap<>(RewardKind.class);
        for (int column = 0; column < results.getColumnStates().size(); column++) {
            var kind = kindOf(kindOf, results.getColumnStates().get(column));
            double[] values = new double[results.getSamplesNumber()];
            for (int sample = 0; sample < values.length; sample++) {
                values[sample] = results.getSolution()[sample][regeneration][column];
            }
            curves.put(kind, Curve.of(kind, values, steady.get(kind)));
        }
        return new Analysis(endpoint, marking, curves, STEP, results.getTimeLimit().doubleValue());
    }

    private static RewardKind kindOf(Map<String, RewardKind> kindOf, RewardRate reward) {
        var kind = kindOf.get(reward.toString());
        if (kind == null) {
            throw new IllegalStateException("Reward sconosciuta: " + reward);
        }
        return kind;
    }

    public Curve curve(RewardKind kind) {
        var curve = curves.get(kind);
        if (curve == null) {
            throw new IllegalArgumentException("Reward non calcolata: " + kind.label());
        }
        return curve;
    }

    /** Valore a regime della reward. */
    public double steady(RewardKind kind) {
        return curve(kind).regime();
    }
}
