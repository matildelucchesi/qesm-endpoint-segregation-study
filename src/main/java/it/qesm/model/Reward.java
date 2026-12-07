package it.qesm.model;

/** Espressioni delle reward per la configurazione analizzata. */
public final class Reward {
    private Reward() {
    }

    public static String forEndpoint(EndpointType endpoint) {
        return switch (endpoint) {
            case ENDPOINT1 -> singleEndpoint(1);
            case ENDPOINT2 -> singleEndpoint(2);
            case SHARED_ENDPOINTS ->
                    "If(Pool==0,ArrivalRate1+ArrivalRate2,0);"
                    + "If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)";
        };
    }

    private static String singleEndpoint(int endpoint) {
        String arrival = "ArrivalRate" + endpoint;
        String atService = "AtService" + endpoint;
        return "If(Pool==0," + arrival + ",0);"
                + "If(" + atService + "<Replicas,Replicas-" + atService + ",0)";
    }

    public static String forThroughput() {
        return forEndpoint(EndpointType.SHARED_ENDPOINTS)
                + ";" + sharedThroughput(1)
                + ";" + sharedThroughput(2);
    }

    /**
     * Throughput di un endpoint: la velocità della sua transizione service,
     * cioè le richieste effettivamente servite (al massimo Replicas) per mu.
     */
    private static String sharedThroughput(int endpoint) {
        return "min(Replicas,AtService1+AtService2)*AtService" + endpoint
                + "/max(1,AtService1+AtService2)*ServiceRate" + endpoint + "/100";
    }
}
