package it.qesm;

import java.util.List;

import it.qesm.model.ExperimentType;
import it.qesm.model.Experiments;
import it.qesm.model.ThroughputResult;
import it.qesm.model.ThroughputScenario;

public class Main {
    public static void main(String[] args) {
        Experiments experiments = new Experiments();
        // Il condiviso si calcola una volta: i suoi risultati servono anche al confronto.
        List<ThroughputResult> sharedLoad =
                experiments.throughputEffects(ThroughputScenario.LOAD_CASES, ExperimentType.THROUGHPUT_LOAD);
        experiments.throughputEffects(ThroughputScenario.MIX_CASES, ExperimentType.THROUGHPUT_MIX);
        experiments.throughputEffectsSegregatedEndpoint(sharedLoad, ExperimentType.SEGREGATION);
        // I transienti escono alla fine: le scale dipendono da tutti i grafici dello stesso carico.
        experiments.publishTransientCharts();
    }
}
