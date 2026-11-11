package it.qesm;

import it.qesm.model.Constants;
import it.qesm.model.Experiments;
import it.qesm.model.EndpointType;

public class Main {
    public static void main(String[] args) {
        for (EndpointType endpoint : EndpointType.values()) {
            System.out.printf("%n=== CAMPAGNA ESPERIMENTALE: %s ===%n", endpoint);
            // Ogni configurazione parte dai parametri iniziali delle service class.
            Experiments experiments = new Experiments();
            experiments.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
            experiments.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
            if(endpoint == EndpointType.SHARED_ENDPOINTS){
                experiments.arrivalRateBothEffects(Constants.ARRIVAL_RATE2, Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.SERVICE_RATE1, Constants.SERVICE_RATE2, endpoint);
                experiments.serviceRateBothEffects(Constants.SERVICE_RATE2, Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1, Constants.ARRIVAL_RATE2, endpoint);
            }
            else{
                experiments.arrivalRateEffects(Constants.ARRIVAL_RATE2, Constants.MAX_REPLICAS,
                        Constants.MAX_CAPACITY, endpoint);
                experiments.serviceRateEffects(Constants.SERVICE_RATE2, Constants.MAX_REPLICAS,
                        Constants.MAX_CAPACITY, endpoint);
            }
        }
    }
}
