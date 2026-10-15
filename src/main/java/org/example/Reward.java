package org.example;

public class Reward { //questa classe quando e perchè va usata?
    public String reward; //string perchè il reward è qualcosa tipo If(Pool==0,ArrivalRate1+ArrivalRate2,0);If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)
    public int state; //state l'ha messo il prof ma non ho capito a che serve

    public Reward(String reward, int state) {
        this.reward = reward;
        this.state = state;
    }
}
