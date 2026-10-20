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

    public int addExperiment(Platform platform, ServiceClass s1) {
        PetriNet p=new PetriNet();
        Marking m=new Marking();
        Endpoint1_replicas net=new Endpoint1_replicas();
        net.build(p, m, s1, platform);

        RegTransient analysis = RegTransient.builder()
                .greedyPolicy(new BigDecimal("12"), new BigDecimal("0.005"))
                .timeStep(new BigDecimal("0.02")).build();

        TransientSolution<DeterministicEnablingState, Marking> solution = 
                analysis.compute(p, m);
        TransientSolution<DeterministicEnablingState, RewardRate> rewardSolution = TransientSolution.computeRewards(false, solution, s1.reward);
        // display transient probabilities
        new TransientSolutionViewer(rewardSolution);
        /* 
        //prova analisi steady-state
        Reward reward1=new Reward("If(Pool==0,ArrivalRate1,0);If(AtService1<Replicas,Replicas-AtService1,0)",0);
        SteadyStateSolution mark=m;
        SteadyStateSolution<RewardRate> analisi=SteadyStateSolution.computeRewards(m, reward1.reward); //rewardrate sarà tipo net.rewards, da fare
        // (Assicurati di usare il builder del motore stazionario corretto per le STPN, es. RegSteadyState)
        RegSteadyState steadyAnalysis = RegSteadyState.builder()
                .epsilon(new BigDecimal("0.0001"))
                .build();

        SteadyStateSolution<Marking> baseSteadySolution = steadyAnalysis.compute(p, m);
        String rewardExpression = "If(Pool==0,ArrivalRate1,0); If(AtService1<Replicas,Replicas-AtService1,0)";
        SteadyStateSolution<RewardRate> finalRewardSolution = SteadyStateSolution.computeRewards(baseSteadySolution, rewardExpression);

        for (Map.Entry<RewardRate, BigDecimal> entry : finalRewardSolution.getSteadyState().entrySet()) {
            RewardRate rewardRate = entry.getKey();
            BigDecimal steadyValue = entry.getValue();
            
            System.out.println("Reward [" + rewardRate + "] a regime = " + steadyValue);
        }*/
        return result;
    }
}
