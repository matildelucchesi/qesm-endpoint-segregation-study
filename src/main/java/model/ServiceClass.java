package model;

public class ServiceClass {
    public int arrivalRate;
    public int serviceRate; //25 per endpoint 1, 50 per endpoint 2. va variato nel main o resta così?
    public String requirements; //requirements cosa è? va nel costruttore? è forse il reward?
    public String reward; //reward ti tipo string o reward
    public ServiceClass(int arrivalRate, int serviceRate, String requirements, String reward) {
        this.arrivalRate = arrivalRate;
        this.serviceRate = serviceRate;
        this.requirements = requirements;
        this.reward=reward;
    }
}
