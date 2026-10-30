package model;
import java.awt.GraphicsEnvironment;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.oristool.models.stpn.RewardRate;
import org.oristool.models.stpn.SteadyStateSolution;
import org.oristool.models.stpn.TransientSolution;
import org.oristool.models.stpn.steady.RegSteadyState;
import org.oristool.models.stpn.trans.RegTransient;
import org.oristool.models.stpn.trees.DeterministicEnablingState;
import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;

import petrinet.Endpoint1_replicas;
import petrinet.Endpoint2_replicas;
import petrinet.Endpointcondivisi;

public class Experiments {
    private ServiceClass serviceclass1, serviceclass2;
    public int result; //non so se int è il tipo giusto
    private PetriNet petrinet;
    private Marking marking;
    private SteadyStateSolution<RewardRate> steadyRewards;
    
    public Experiments() {
        this.serviceclass1 = new ServiceClass(Constants.ARRIVAL_RATE1, Constants.SERVICE_RATE1, Constants.REQUIREMENTS);
        this.serviceclass2 = new ServiceClass(Constants.ARRIVAL_RATE2, Constants.SERVICE_RATE2, Constants.REQUIREMENTS);
        //this.result = result;
        this.petrinet=new PetriNet();
        this.marking=new Marking();
    }

    //secondo me qui gli va passata la service class per capire se stiamo parlando dell'endpoint 1 o 2. se si fa un if si può anche 
    //evitare di usare la funzione sotto buildPetriNetSharedEndpoint e costruire in base all'if, un oggetto di tipo endpoint condivisi o no
    public void buildPetriNetSingleEndpoint(Platform platform, EndpointType endpoint) {
        // Ogni configurazione deve avere una rete e una marcatura indipendenti.
        this.petrinet = new PetriNet();
        this.marking = new Marking();
        this.steadyRewards = null;

        switch (endpoint) {
            case ENDPOINT1:
                Endpoint1_replicas.build(
                        petrinet, marking, serviceclass1, platform);
                break;

            case ENDPOINT2:
                Endpoint2_replicas.build(
                        petrinet, marking, serviceclass2, platform);
                break;
        }

        System.out.printf("%n--- CONFIGURAZIONE: capacity=%d, replicas=%d, pool totale=%d ---%n",
                platform.capacity, platform.replicas, platform.capacity * platform.replicas);
        System.out.printf("Arrivi=%d richieste/unita di tempo; tasso di servizio: %d",
                this.serviceclass1.arrivalRate, this.serviceclass1.serviceRate);
    }

    public void buildPetriNetSharedEndpoint(Platform platform) {
        // Ogni configurazione deve avere una rete e una marcatura indipendenti.
        this.petrinet = new PetriNet();
        this.marking = new Marking();
        this.steadyRewards = null;
        Endpointcondivisi.build(this.petrinet, this.marking, this.serviceclass1, this.serviceclass2, platform);
        System.out.printf("%n--- CONFIGURAZIONE: capacity=%d, replicas=%d, pool totale=%d ---%n",
                platform.capacity, platform.replicas, platform.capacity * platform.replicas);
        //System.out.printf("Arrivi=%d richieste/unita di tempo; tasso di servizio: %d",
                //this.serviceclass1.arrivalRate, this.serviceclass1.serviceRate);
    }

    public void replicaEffects(int max_replica, int max_capacity) {
        // Varia il numero di repliche; la capacita per replica rimane fissa.
        System.out.println("\n=== STUDIO: EFFETTO DEL NUMERO DI REPLICHE ===");
        for (int replicas=1; replicas<=max_replica; replicas++){
            Platform p = new Platform(max_capacity, replicas);
            buildPetriNetSingleEndpoint(p, EndpointType.ENDPOINT2);
            //buildPetriNetSharedEndpoint(p);
            transientAnalysis(ExperimentType.REPLICAS);
            steadyStateAnalysis();
        }
    }

    public void capacityEffects(int max_replica, int max_capacity){
        // Varia la capacita per replica; il numero di repliche rimane fisso.
        System.out.println("\n=== STUDIO: EFFETTO DELLA CAPACITA ===");
        for (int capacity=1; capacity<=max_capacity; capacity++){
            Platform p = new Platform(capacity, max_replica);
            buildPetriNetSingleEndpoint(p, EndpointType.ENDPOINT2);
            //buildPetriNetSharedEndpoint(p);
            transientAnalysis(ExperimentType.CAPACITY);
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
            buildPetriNetSingleEndpoint(p, EndpointType.ENDPOINT2);
            //buildPetriNetSharedEndpoint(p);
            transientAnalysis(ExperimentType.ARRIVAL_RATE);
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
            buildPetriNetSingleEndpoint(p, EndpointType.ENDPOINT2);
            //buildPetriNetSharedEndpoint(p);
            transientAnalysis(ExperimentType.SERVICE_RATE);
            steadyStateAnalysis();
        }
    }

    public void transientAnalysis() {
        transientAnalysis(ExperimentType.SINGLE_CONFIGURATION);
    }

    public void transientAnalysis(ExperimentType experimentType) {
        // Le reward istantanee descrivono l'evoluzione nel tempo.
        System.out.println("[TRANSIENTE] Avvio: intervallo 0-30, passo 0.1, soglia greedy 0.005.");
        RegTransient analysis = RegTransient.builder()
                .greedyPolicy(new BigDecimal("30"), new BigDecimal("0.005"))
                .timeStep(new BigDecimal("0.1")).build();

        TransientSolution<DeterministicEnablingState, Marking> solution = 
                analysis.compute(this.petrinet, this.marking);
        var results = TransientSolution.computeRewards(false, solution, rewardExpressions());
        var charts = new TransientCharts(results, getSteadyRewards().getSteadyState(), marking,
                isSharedEndpoint(), singleEndpointNumber(), experimentType);
        saveTransientChart(charts, experimentType);
        System.out.println("[TRANSIENTE] Calcolo terminato. Grafico salvato; campioni non stampati.");
        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(() -> {
                var viewer = new JFrame(charts.getTitle());
                viewer.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                viewer.setContentPane(charts);
                viewer.pack();
                viewer.setLocationByPlatform(true);
                viewer.setVisible(true);
            });
        }
    }

    private boolean isSharedEndpoint() {
        return petrinet.getPlace("ArrivalRate1") != null
                && petrinet.getPlace("ArrivalRate2") != null;
    }

    private int singleEndpointNumber() {
        return petrinet.getPlace("ArrivalRate1") != null ? 1 : 2;
    }

    private String rewardExpressions() {
        return isSharedEndpoint() ? Reward.REWARD_SHARED_ENDPOINT : Reward.REWARD_SINGLE_ENDPOINT
                .replace("ArrivalRate1", "ArrivalRate" + singleEndpointNumber())
                .replace("AtService1", "AtService" + singleEndpointNumber());
    }

    private void saveTransientChart(TransientCharts charts, ExperimentType experimentType) {
        Path directory = Path.of("output", "grafici");
        try {
            Files.createDirectories(directory);
            String prefix = String.format("transiente-%s-%s-cap%d-rep%d-arr%d-%d-srv%d-%d",
                    experimentType.fileLabel(),
                    isSharedEndpoint() ? "condiviso" : "endpoint" + singleEndpointNumber(),
                    marking.getTokens("Capacity"), marking.getTokens("Replicas"),
                    singleEndpointNumber(), marking.getTokens("ArrivalRate" + singleEndpointNumber()),
                    singleEndpointNumber(), marking.getTokens("ServiceRate" + singleEndpointNumber()));
            if (isSharedEndpoint()) {
                prefix += String.format("-arr2-%d-srv2-%d",
                        marking.getTokens("ArrivalRate2"), marking.getTokens("ServiceRate2"));
            }
            Path file = Files.createTempFile(directory, prefix + "-", ".png");
            ImageIO.write(charts.toImage(), "png", file.toFile());
            System.out.println("[TRANSIENTE] Grafico salvato: " + file.toAbsolutePath());
        } catch (IOException exception) {
            throw new UncheckedIOException("Impossibile salvare il grafico transiente in "
                    + directory.toAbsolutePath(), exception);
        }
    }

    public void steadyStateAnalysis() {
        // Questi sono valori medi nel lungo periodo, non campioni del transiente.
        var finalRewardSolution = getSteadyRewards(); //perchè usa var?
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

    private SteadyStateSolution<RewardRate> getSteadyRewards() {
        // Riutilizza il risultato per il grafico e la stampa della stessa configurazione.
        if (steadyRewards != null) {
            return steadyRewards;
        }
        System.out.println("[REGIME] Avvio del calcolo dei valori medi nel lungo periodo.");
        RegSteadyState analisi = RegSteadyState.builder().build();
        SteadyStateSolution<Marking> baseSteadySolution = analisi.compute(this.petrinet, this.marking);
        steadyRewards = SteadyStateSolution.computeRewards(baseSteadySolution, rewardExpressions());
        return steadyRewards;
    }
}
