package model;

public class ServiceClassShared {
    public int arrivalRate1;
    public int arrivalRate2;
    public int serviceRate1; 
    public int serviceRate2;
    public int requirements; 

    public ServiceClassShared(int arrivalRate1, int arrivalRate2, int serviceRate1, int serviceRate2, int requirements) {
        this.arrivalRate1 = arrivalRate1;
        this.arrivalRate2 = arrivalRate2;
        this.serviceRate1 = serviceRate1;
        this.serviceRate2 = serviceRate2;
        this.requirements = requirements;
    }
}