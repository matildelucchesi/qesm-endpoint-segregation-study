package it.qesm;

import java.util.List;

import it.qesm.model.Constants;
import it.qesm.model.Experiments;
import it.qesm.model.ThroughputScenario;
import it.qesm.model.EndpointType;
import it.qesm.model.ExperimentType;
import it.qesm.model.ThroughputResult;

public class Main {
    public static void main(String[] args) {
        for (EndpointType endpoint : EndpointType.values()) {
            // Ogni configurazione parte dai parametri iniziali delle service class.
            Experiments experiments = new Experiments();
            // Per ora si eseguono solo gli studi di throughput; gli altri sono commentati.
            // experiments.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
            // experiments.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
            if(endpoint == EndpointType.SHARED_ENDPOINTS){
                // experiments.arrivalRateBothEffects(Constants.ARRIVAL_RATE2, Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.SERVICE_RATE1, Constants.SERVICE_RATE2, endpoint);
                // experiments.serviceRateBothEffects(Constants.SERVICE_RATE2, Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1, Constants.ARRIVAL_RATE2, endpoint);
                // Il condiviso si calcola una volta: i suoi risultati servono anche al confronto.
                List<ThroughputResult> sharedLoad =
                        experiments.throughputEffects(ThroughputScenario.LOAD_CASES, ExperimentType.THROUGHPUT_LOAD);
                experiments.throughputEffects(ThroughputScenario.MIX_CASES, ExperimentType.THROUGHPUT_MIX);
                experiments.throughputEffectsSegregatedEndpoint(sharedLoad, ExperimentType.SEGREGATION);
            }
            // else{
            //     experiments.arrivalRateEffects(Constants.ARRIVAL_RATE2, Constants.MAX_REPLICAS,
            //             Constants.MAX_CAPACITY, endpoint);
            //     experiments.serviceRateEffects(Constants.SERVICE_RATE2, Constants.MAX_REPLICAS,
            //             Constants.MAX_CAPACITY, endpoint);
            // }
        }
    }
}
