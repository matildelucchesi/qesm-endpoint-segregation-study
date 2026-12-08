package it.qesm.model;

/** Tassi di un endpoint: arrivi e servizio (in centesimi), modificati dagli studi. */
public class ServiceClass {
    private int arrivalRate;
    private int serviceRate;

    public ServiceClass(int arrivalRate, int serviceRate) {
        this.arrivalRate = arrivalRate;
        this.serviceRate = serviceRate;
    }

    public int getArrivalRate() {
        return arrivalRate;
    }

    public void setArrivalRate(int arrivalRate) {
        this.arrivalRate = arrivalRate;
    }

    public int getServiceRate() {
        return serviceRate;
    }

    public void setServiceRate(int serviceRate) {
        this.serviceRate = serviceRate;
    }
}
