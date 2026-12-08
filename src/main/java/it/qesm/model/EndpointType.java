package it.qesm.model;

import java.util.List;

public enum EndpointType {
    ENDPOINT1(List.of(1)),
    ENDPOINT2(List.of(2)),
    SHARED_ENDPOINTS(List.of(1, 2));

    private final List<Integer> numbers;

    EndpointType(List<Integer> numbers) {
        this.numbers = numbers;
    }

    /** Numeri degli endpoint presenti nella rete (1, 2 oppure entrambi). */
    public List<Integer> numbers() {
        return numbers;
    }

    public static EndpointType single(int endpoint) {
        return endpoint == 1 ? ENDPOINT1 : ENDPOINT2;
    }
}
