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
        System.out.printf("%n--- CONFIGURAZIONE: capacity=%d, replicas=%d, pool totale=%d ---%n",
                platform.capacity, platform.replicas, platform.capacity * platform.replicas);
        System.out.printf("Arrivi=%d richieste/unita di tempo; tasso di servizio: %d",
                this.serviceclass1.arrivalRate, this.serviceclass1.serviceRate);
    }

    public void replicaEffects(int max_replica, int max_capacity) {
        // Varia il numero di repliche; la capacita per replica rimane fissa.
        System.out.println("\n=== STUDIO: EFFETTO DEL NUMERO DI REPLICHE ===");
        for (int replicas=1; replicas<=max_replica; replicas++){
            Platform p = new Platform(max_capacity, replicas);
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void capacityEffects(int max_replica, int max_capacity){
        // Varia la capacita per replica; il numero di repliche rimane fisso.
        System.out.println("\n=== STUDIO: EFFETTO DELLA CAPACITA ===");
        for (int capacity=1; capacity<=max_capacity; capacity++){
            Platform p = new Platform(capacity, max_replica);
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void arrivalRateEffects(int max_rate, int max_replica, int max_capacity, int service_rate){
        // Varia il tasso di arrivo; capacita e repliche rimangono fisse.
        System.out.println("\n=== STUDIO: EFFETTO DEL TASSO DI ARRIVO ===");
        Platform p = new Platform(max_capacity, max_replica);
        this.serviceclass1.serviceRate=service_rate;
        for (int rate=1; rate<=max_rate; rate++){
            this.serviceclass1.arrivalRate=rate;
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void serviceRateEffects(int max_service_rate, int max_replica, int max_capacity, int arrival_rate){
        // Varia il tasso di arrivo; capacita e repliche rimangono fisse.
        System.out.println("\n=== STUDIO: EFFETTO DEL TASSO DI SERVIZIO ===");
        Platform p = new Platform(max_capacity, max_replica);
        this.serviceclass1.arrivalRate=arrival_rate;
        for (int rate=15; rate<=max_service_rate; rate=rate+5){
            this.serviceclass1.serviceRate=rate;
            buildPetriNetSingleEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void transientAnalysis(){
        // Le reward istantanee descrivono l'evoluzione nel tempo.
        System.out.println("[TRANSIENTE] Avvio: intervallo 0-30, passo 0.02, soglia greedy 0.005.");
        RegTransient analysis = RegTransient.builder()
                .greedyPolicy(new BigDecimal("30"), new BigDecimal("0.005"))
                .timeStep(new BigDecimal("0.02")).build();

        TransientSolution<DeterministicEnablingState, Marking> solution = 
                analysis.compute(this.petrinet, this.marking);
       var results = TransientSolution.computeRewards(false, solution, Reward.EXPRESSIONS);
       System.out.println("[TRANSIENTE] Calcolo terminato. Grafico disattivato; campioni non stampati.");
       //new TransientSolutionViewer(results);
    }

    public void steadyStateAnalysis() {
        // Questi sono valori medi nel lungo periodo, non campioni del transiente.
        System.out.println("[REGIME] Avvio del calcolo dei valori medi nel lungo periodo.");
        RegSteadyState analisi = RegSteadyState.builder().build();
        SteadyStateSolution<Marking> baseSteadySolution = analisi.compute(this.petrinet, this.marking);
        SteadyStateSolution<RewardRate> finalRewardSolution = SteadyStateSolution.computeRewards(baseSteadySolution, Reward.EXPRESSIONS);

        for (Map.Entry<RewardRate, BigDecimal> entry : finalRewardSolution.getSteadyState().entrySet()) {
            RewardRate rewardRate = entry.getKey();
            BigDecimal steadyValue = entry.getValue();
            System.out.println("[REGIME] " + (rewardRate.toString().contains("Pool==0")
                    ? "Tasso medio di rifiuto (richieste/unita di tempo, non percentuale)"
                    : "Numero medio di repliche inattive") + " = " + steadyValue);
            System.out.println("         Espressione: " + rewardRate);
        }
        System.out.println("[REGIME] Calcolo terminato. Fine configurazione.");
    }
}
