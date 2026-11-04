package it.qesm.model;

public class ServiceClass {
    private int arrivalRate;
    private int serviceRate; //25 per endpoint 1, 50 per endpoint 2. va variato nel main o resta così?
    private final int requirements; //requirements cosa è? va nel costruttore? è forse il reward?

    public ServiceClass(int arrivalRate, int serviceRate, int requirements) {
        this.arrivalRate = arrivalRate;
        this.serviceRate = serviceRate;
        this.requirements = requirements;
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

    public int getRequirements() {
        return requirements;
    }
};



