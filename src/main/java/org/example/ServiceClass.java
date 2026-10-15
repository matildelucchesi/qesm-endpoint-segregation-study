package org.example;

public class ServiceClass {
    public double arrivalRate;
    public int serviceRate; //25 per endpoint 1, 50 per endpoint 2. va variato nel main o resta così?
    public String requirements; //requirements cosa è? va nel costruttore?

    public ServiceClass(double arrivalRate, int serviceRate, String requirements) {
        this.arrivalRate = arrivalRate;
        this.serviceRate = serviceRate;
        this.requirements = requirements;
    }
}
