import model.Constants;
import model.Experiments;
import model.EndpointType;

public class Main {
    public static void main(String[] args) {
        for (EndpointType endpoint : EndpointType.values()) {
            System.out.printf("%n=== CAMPAGNA ESPERIMENTALE: %s ===%n", endpoint);
            // Ogni configurazione parte dai parametri iniziali delle service class.
            Experiments experiments = new Experiments();
            experiments.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
            experiments.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
            experiments.arrivalRateEffects(Constants.ARRIVAL_RATE2, Constants.MAX_REPLICAS,
                    Constants.MAX_CAPACITY, Constants.SERVICE_RATE1, endpoint);
            experiments.serviceRateEffects(Constants.SERVICE_RATE2, Constants.MAX_REPLICAS,
                    Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1, endpoint);
        }
    }
}
