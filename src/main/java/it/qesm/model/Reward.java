package it.qesm.model;

import java.util.EnumMap;
import java.util.Map;

/**
 * Espressioni delle reward, ciascuna associata al suo {@link RewardKind}: chi le usa sa gia'
 * che cosa misura ogni espressione, senza doverla riconoscere dal testo.
 */
public final class Reward {
    private Reward() {
    }

    /**
     * Reward della rete indicata: sempre rifiuto e repliche inattive; con {@code throughput}
     * anche throughput e repliche occupate di ogni endpoint presente e, nel pool condiviso,
     * il rifiuto di ciascun endpoint.
     */
    public static Map<RewardKind, String> of(EndpointType endpoint, boolean throughput) {
        return endpoint == EndpointType.SHARED_ENDPOINTS
                ? shared(throughput)
                : single(endpoint == EndpointType.ENDPOINT1 ? 1 : 2, throughput);
    }

    private static Map<RewardKind, String> single(int endpoint, boolean throughput) {
        String atService = "AtService" + endpoint;
        var rewards = new EnumMap<RewardKind, String>(RewardKind.class);
        rewards.put(RewardKind.REJECTION, "If(Pool==0,ArrivalRate" + endpoint + ",0)");
        rewards.put(RewardKind.IDLE, "If(" + atService + "<Replicas,Replicas-" + atService + ",0)");
        if (throughput) {
            // Throughput: velocita' della transizione service, cioe' repliche occupate per mu.
            String busy = "min(Replicas," + atService + ")";
            rewards.put(RewardKind.busy(endpoint), busy);
            rewards.put(RewardKind.throughput(endpoint), busy + "*ServiceRate" + endpoint + "/100");
        }
        return rewards;
    }

    private static Map<RewardKind, String> shared(boolean throughput) {
        var rewards = new EnumMap<RewardKind, String>(RewardKind.class);
        rewards.put(RewardKind.REJECTION, "If(Pool==0,ArrivalRate1+ArrivalRate2,0)");
        rewards.put(RewardKind.IDLE,
                "If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)");
        if (throughput) {
            for (int endpoint = 1; endpoint <= 2; endpoint++) {
                // Il pool pieno respinge le richieste di entrambi: rifiuto di E_i = lambda_i * P(Pool==0).
                rewards.put(RewardKind.rejection(endpoint), "If(Pool==0,ArrivalRate" + endpoint + ",0)");
                // Le repliche al lavoro (al massimo Replicas) si dividono in proporzione alle
                // richieste di ciascun endpoint, come nelle transizioni service della rete.
                String busy = "min(Replicas,AtService1+AtService2)*AtService" + endpoint
                        + "/max(1,AtService1+AtService2)";
                rewards.put(RewardKind.busy(endpoint), busy);
                rewards.put(RewardKind.throughput(endpoint), busy + "*ServiceRate" + endpoint + "/100");
            }
        }
        return rewards;
    }
}
