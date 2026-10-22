package model;

import org.oristool.models.stpn.RewardRate;

public class Reward { //questa classe quando e perchè va usata?
     public static final RewardRate REJECTION_RATE =
            RewardRate.fromString("If(Pool==0,ArrivalRate1,0)"+"If(AtService1<Replicas,Replicas-AtService1,0)");
}
