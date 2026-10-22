package model;
import java.math.BigDecimal;
import java.util.Map;

import org.oristool.models.stpn.RewardRate;
import org.oristool.models.stpn.SteadyStateSolution;
import org.oristool.models.stpn.TransientSolution;
import org.oristool.models.stpn.TransientSolutionViewer;
import org.oristool.models.stpn.steady.RegSteadyState;
import org.oristool.models.stpn.trans.RegTransient;
import org.oristool.models.stpn.trees.DeterministicEnablingState;
import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;

import petrinet.Endpoint1_replicas;

public class Experiments {
    public ServiceClass serviceclass1, serviceclass2;
    public Platform platform;
    public int result; //non so se int è il tipo giusto

    public Experiments(Platform p, ServiceClass s1, ServiceClass s2, int result) {
        this.platform = p;
        this.serviceclass1 = s1;
        this.serviceclass2 = s2;
        this.result = result;
    }

    public int addExperiment(Platform platform, ServiceClass s1, int capacity, int replicas, int arrivalrate, int servicerate) {
        PetriNet p=new PetriNet();
        Marking m=new Marking();
        Endpoint1_replicas net=new Endpoint1_replicas();
        net.build(p, m, s1, platform);

        RegTransient analysis = RegTransient.builder()
                .greedyPolicy(new BigDecimal("12"), new BigDecimal("0.005"))
                .timeStep(new BigDecimal("0.02")).build();

        TransientSolution<DeterministicEnablingState, Marking> solution = 
                analysis.compute(p, m);
       // RewardRate myReward = RewardRate.fromString("If(Pool==0,ArrivalRate1,0);If(AtService1<Replicas,Replicas-AtService1,0)"); 
       var results = TransientSolution.computeRewards(false, solution, Reward.REJECTION_RATE);
        new TransientSolutionViewer(results);

        RegSteadyState analisi = RegSteadyState.builder().build();
        SteadyStateSolution<Marking> baseSteadySolution = analisi.compute(p, m);
        SteadyStateSolution<RewardRate> finalRewardSolution = SteadyStateSolution.computeRewards(baseSteadySolution, s1.reward);

        // 2. Prendi direttamente il valore numerico dalla mappa dei risultati a regime
        for (Map.Entry<RewardRate, BigDecimal> entry : finalRewardSolution.getSteadyState().entrySet()) {
            RewardRate rewardRate = entry.getKey();
            BigDecimal steadyValue = entry.getValue();
            if(rewardRate.toString().contains("Pool==0")){
                double rejectionRate = steadyValue.doubleValue();
                if (rejectionRate < 1.0)
                    System.out.println("Reward: " + rewardRate + " = " + steadyValue + " capacity: " + capacity + " replicas: "+ replicas + " arrivalrate: " + arrivalrate + " servcerate: "+ servicerate);
            }
        }
        return result;
    }
}
