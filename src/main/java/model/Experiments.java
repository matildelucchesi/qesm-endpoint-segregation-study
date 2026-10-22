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
    private ServiceClass serviceclass1, serviceclass2;
    public int result; //non so se int è il tipo giusto
    private PetriNet petrinet;
    private Marking marking;
    
    public Experiments() {
        this.serviceclass1 = new ServiceClass(Constants.ARRIVAL_RATE1, Constants.SERVICE_RATE1, Constants.REQUIREMENTS);
        this.serviceclass2 = new ServiceClass(Constants.ARRIVAL_RATE2, Constants.SERVICE_RATE2, Constants.REQUIREMENTS);
        //this.result = result;
        this.petrinet=new PetriNet();
        this.marking=new Marking();
    }

    public void buildPetriNetSingleEndpoint(Platform platform) {
        // Ogni configurazione deve avere una rete e una marcatura indipendenti.
        this.petrinet = new PetriNet();
        this.marking = new Marking();
        Endpoint1_replicas.build(this.petrinet, this.marking, this.serviceclass1, platform);
    }

    public void replicaEffects(int max_replica, int max_capacity) {
        for (int replicas=1; replicas<=max_replica; replicas++){
            Platform p = new Platform(max_capacity, replicas);
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void capacityEffects(int max_replica, int max_capacity){
        for (int capacity=1; capacity<=max_capacity; capacity++){
            Platform p = new Platform(capacity, max_replica);
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void arrivalRateEffects(int max_rate, int max_replica, int max_capacity){
        Platform p = new Platform(max_capacity, max_replica);
        for (int rate=1; rate<=max_rate; rate++){
            this.serviceclass1.arrivalRate=rate;
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void transientAnalysis(){
        RegTransient analysis = RegTransient.builder()
                .greedyPolicy(new BigDecimal("12"), new BigDecimal("0.005"))
                .timeStep(new BigDecimal("0.02")).build();

        TransientSolution<DeterministicEnablingState, Marking> solution = 
                analysis.compute(this.petrinet, this.marking);
       var results = TransientSolution.computeRewards(false, solution, Reward.EXPRESSIONS);
       //new TransientSolutionViewer(results);
    }

    public void steadyStateAnalysis() {
        RegSteadyState analisi = RegSteadyState.builder().build();
        SteadyStateSolution<Marking> baseSteadySolution = analisi.compute(this.petrinet, this.marking);
        SteadyStateSolution<RewardRate> finalRewardSolution = SteadyStateSolution.computeRewards(baseSteadySolution, Reward.EXPRESSIONS);

        for (Map.Entry<RewardRate, BigDecimal> entry : finalRewardSolution.getSteadyState().entrySet()) {
            RewardRate rewardRate = entry.getKey();
            BigDecimal steadyValue = entry.getValue();
            if(rewardRate.toString().contains("Pool==0")){
                double rejectionRate = steadyValue.doubleValue();
                if (rejectionRate < 1.0)
                    System.out.println("Reward: " + rewardRate + " = " + steadyValue); // + " capacity: " //+ capacity + " replicas: "+ replicas + " arrivalrate: " + arrivalrate + " servicerate: "+ servicerate);
            }
        }
    }
}
