package model;

import org.oristool.models.stpn.RewardRate;

public class Reward { 
     public static final String REWARD_SINGLE_ENDPOINT =
            "If(Pool==0,ArrivalRate1,0);" +
            "If(AtService1<Replicas,Replicas-AtService1,0)";
     public static final String REWARD_SHARED_ENDPOINT =
            "If(Pool==0,ArrivalRate1+ArrivalRate2,0);"+
            "If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)";
}
