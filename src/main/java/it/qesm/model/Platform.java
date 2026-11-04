package it.qesm.model;

public class Platform {
    private final int capacity;
    private final int replicas;

    public Platform(int capacity, int replicas) {
        this.capacity = capacity;
        this.replicas = replicas;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getReplicas() {
        return replicas;
    }
}
