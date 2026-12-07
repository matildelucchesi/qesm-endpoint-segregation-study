package it.qesm.model;
import java.awt.GraphicsEnvironment;
import java.util.List;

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
import org.oristool.models.gspn.GSPNTransient;
import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;

import it.qesm.petrinet.Endpoint1_replicas;
import it.qesm.petrinet.Endpoint2_replicas;
import it.qesm.petrinet.Endpointcondivisi;

public class Experiments {
    private ServiceClass serviceclass1, serviceclass2;
    private PetriNet petrinet;
    private Marking marking;
    private EndpointType endpointType;
    private SteadyStateSolution<RewardRate> steadyRewards;
    
    public Experiments() {
        this.serviceclass1 = new ServiceClass(Constants.ARRIVAL_RATE1, Constants.SERVICE_RATE1, Constants.REQUIREMENTS);
        this.serviceclass2 = new ServiceClass(Constants.ARRIVAL_RATE2, Constants.SERVICE_RATE2, Constants.REQUIREMENTS);
        this.petrinet=new PetriNet();
        this.marking=new Marking();
    }

    private ServiceClass serviceClassFor(EndpointType endpoint) {
        return switch (endpoint) {
            case ENDPOINT1 -> serviceclass1;
            case ENDPOINT2 -> serviceclass2;
            default -> null;
        };
    }

    /** Costruisce la configurazione selezionata per lo studio. */
    public void buildPetriNet(Platform platform, EndpointType endpoint) {
        switch (endpoint) {
            case ENDPOINT1, ENDPOINT2 -> buildPetriNetSingleEndpoint(platform, endpoint);
            case SHARED_ENDPOINTS -> buildPetriNetSharedEndpoint(platform);
        }
    }

    public void buildPetriNetSingleEndpoint(Platform platform, EndpointType endpoint) {
        if (endpoint == EndpointType.SHARED_ENDPOINTS) {
            throw new IllegalArgumentException("Per il pool condiviso usare buildPetriNet o buildPetriNetSharedEndpoint");
        }
        // Ogni configurazione deve avere una rete e una marcatura indipendenti.
        this.petrinet = new PetriNet();
        this.marking = new Marking();
        this.steadyRewards = null;

        ServiceClass selectedClass = serviceClassFor(endpoint);
        switch (endpoint) {
            case ENDPOINT1:
                Endpoint1_replicas.build(
                        petrinet, marking, selectedClass, platform);
                break;

            case ENDPOINT2:
                Endpoint2_replicas.build(
                        petrinet, marking, selectedClass, platform);
                break;
        }

        this.endpointType = endpoint;
        System.out.printf("%n--- CONFIGURAZIONE: capacity=%d, replicas=%d, pool totale=%d ---%n",
                platform.getCapacity(), platform.getReplicas(), platform.getCapacity() * platform.getReplicas());
        System.out.printf("Arrivi=%d richieste/unita di tempo; tasso di servizio: %d",
                selectedClass.getArrivalRate(), selectedClass.getServiceRate());
    }

    public void buildPetriNetSharedEndpoint(Platform platform) {
        // Ogni configurazione deve avere una rete e una marcatura indipendenti.
        this.petrinet = new PetriNet();
        this.marking = new Marking();
        this.steadyRewards = null;
        this.endpointType = EndpointType.SHARED_ENDPOINTS;
        Endpointcondivisi.build(this.petrinet, this.marking, this.serviceclass1, this.serviceclass2, platform);
        System.out.printf("%n--- CONFIGURAZIONE: capacity=%d, replicas=%d, pool totale=%d ---%n",
                platform.getCapacity(), platform.getReplicas(), platform.getCapacity() * platform.getReplicas());
        //System.out.printf("Arrivi=%d richieste/unita di tempo; tasso di servizio: %d",
                //this.serviceclass1.getArrivalRate(), this.serviceclass1.getServiceRate());
    }

    public void replicaEffects(int max_replica, int max_capacity, EndpointType endpoint) {
        // Varia il numero di repliche; la capacita per replica rimane fissa.
        System.out.println("\n=== STUDIO: EFFETTO DEL NUMERO DI REPLICHE ===");
        for (int replicas=1; replicas<=max_replica; replicas++){
            Platform p = new Platform(max_capacity, replicas);
            buildPetriNet(p, endpoint);
            transientAnalysis(ExperimentType.REPLICAS);
            steadyStateAnalysis();
        }
    }

    public void capacityEffects(int max_replica, int max_capacity, EndpointType endpoint) {
        // Varia la capacita per replica; il numero di repliche rimane fisso.
        System.out.println("\n=== STUDIO: EFFETTO DELLA CAPACITA ===");
        for (int capacity=1; capacity<=max_capacity; capacity++){
            Platform p = new Platform(capacity, max_replica);
            buildPetriNet(p, endpoint);
            transientAnalysis(ExperimentType.CAPACITY);
            steadyStateAnalysis();
        }
    }

    public void arrivalRateEffects(int max_rate, int max_replica, int max_capacity, EndpointType endpoint) {
        // Varia il tasso di arrivo; capacita e repliche rimangono fisse.
        System.out.println("\n=== STUDIO: EFFETTO DEL TASSO DI ARRIVO ===");
        ServiceClass selectedClass = serviceClassFor(endpoint);
        Platform p = new Platform(max_capacity, max_replica);
        switch (endpoint){
            case ENDPOINT1: 
                            selectedClass.setServiceRate(Constants.SERVICE_RATE1); 
                            break;
            case ENDPOINT2: 
                            selectedClass.setServiceRate(Constants.SERVICE_RATE2);
                            break; 
        }
        for (int rate=1; rate<=max_rate; rate++){
            selectedClass.setArrivalRate(rate);
            buildPetriNet(p, endpoint);
            transientAnalysis(ExperimentType.ARRIVAL_RATE);
            steadyStateAnalysis();
        }
    }

    public void serviceRateEffects(int max_service_rate, int max_replica, int max_capacity, EndpointType endpoint) {
        // Varia il tasso di servizio; capacita e repliche rimangono fisse.
        System.out.println("\n=== STUDIO: EFFETTO DEL TASSO DI SERVIZIO ===");
        ServiceClass selectedClass = serviceClassFor(endpoint);
        Platform p = new Platform(max_capacity, max_replica);
        switch (endpoint){
            case ENDPOINT1: 
                            selectedClass.setArrivalRate(Constants.ARRIVAL_RATE1); 
                            break;
            case ENDPOINT2: 
                            selectedClass.setArrivalRate(Constants.ARRIVAL_RATE2);
                            break; 
        }
        for (int rate=15; rate<=max_service_rate; rate=rate+5){
            selectedClass.setServiceRate(rate);
            buildPetriNet(p, endpoint);
            transientAnalysis(ExperimentType.SERVICE_RATE);
            steadyStateAnalysis();
        }
    }

    public void arrivalRateBothEffects(int max_rate, int max_replica, int max_capacity, int service_rate1, int service_rate2, EndpointType endpoint) {
        System.out.println("\n=== STUDIO: EFFETTO DEL TASSO DI ARRIVO ===");
        Platform p = new Platform(max_capacity, max_replica);
        this.serviceclass1.setServiceRate(service_rate1);
        this.serviceclass2.setServiceRate(service_rate2);
        for (int rate = 1; rate <= max_rate; rate++) {
            this.serviceclass1.setArrivalRate(rate);
            this.serviceclass2.setArrivalRate(rate * 2); 
            buildPetriNet(p, endpoint);
            transientAnalysis(ExperimentType.ARRIVAL_RATE);
            steadyStateAnalysis();
        }
    }

    public void serviceRateBothEffects(int max_rate, int max_replica, int max_capacity, int arrival_rate1, int arrival_rate2, EndpointType endpoint) {
        System.out.println("\n=== STUDIO: EFFETTO DEL TASSO DI SERVIZIO ===");
        Platform p = new Platform(max_capacity, max_replica);
        this.serviceclass1.setArrivalRate(arrival_rate1);
        this.serviceclass2.setArrivalRate(arrival_rate2);
        for (int rate = 15; rate <= max_rate; rate=rate+5) {
            this.serviceclass1.setServiceRate(rate);
            this.serviceclass2.setServiceRate(rate * 2); 
            buildPetriNet(p, endpoint);
            transientAnalysis(ExperimentType.SERVICE_RATE);
            steadyStateAnalysis();
        }
    }

    public void throughputEffects(List<ThroughputScenario> cases, ExperimentType type){
        System.out.printf("%n=== STUDIO: %s ===%n", type.title().toUpperCase());
        Platform p = new Platform(Constants.MAX_CAPACITY, Constants.MAX_REPLICAS);
        for (ThroughputScenario scenario : cases) {
            this.serviceclass1.setArrivalRate(scenario.arrivalRate1());
            this.serviceclass2.setArrivalRate(scenario.arrivalRate2());
            this.serviceclass1.setServiceRate(scenario.serviceRate1());
            this.serviceclass2.setServiceRate(scenario.serviceRate2()); 
            // Carico totale offerto al pool: rho = (l1/mu1 + l2/mu2) / repliche.
            double rho = (scenario.arrivalRate1() * 100.0 / scenario.serviceRate1()
                    + scenario.arrivalRate2() * 100.0 / scenario.serviceRate2()) / p.getReplicas();
            System.out.printf("%n--- CASO: %s (rho=%.2f) ---%n", scenario.name(), rho);
            System.out.printf("Endpoint 1: arrivi=%d, servizio=%d; Endpoint 2: arrivi=%d, servizio=%d%n",
                    scenario.arrivalRate1(), scenario.serviceRate1(),
                    scenario.arrivalRate2(), scenario.serviceRate2());

            buildPetriNetSharedEndpoint(p);
            transientAnalysis(type);
            steadyStateAnalysis();
            printSteadyThroughput(scenario);
        }
    }

    /** Throughput a regime per endpoint: X_i = lambda_i * (1 - P(Pool==0)). */
    private void printSteadyThroughput(ThroughputScenario scenario) {
        double totalArrivals = scenario.arrivalRate1() + scenario.arrivalRate2();
        double rejectionRate = getSteadyRewards().getSteadyState().entrySet().stream()
                .filter(entry -> entry.getKey().toString().contains("Pool==0"))
                .mapToDouble(entry -> entry.getValue().doubleValue())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Reward di rifiuto mancante"));
        double rejectionProbability = rejectionRate / totalArrivals;
        double x1 = scenario.arrivalRate1() * (1 - rejectionProbability);
        double x2 = scenario.arrivalRate2() * (1 - rejectionProbability);
        System.out.printf("[REGIME] Probabilita di rifiuto = %.4f%n", rejectionProbability);
        System.out.printf("[REGIME] Throughput E1 = %.4f, E2 = %.4f, totale = %.4f%n",
                x1, x2, x1 + x2);
    }
    
    public void transientAnalysis(ExperimentType experimentType) {
        // Le reward istantanee descrivono l'evoluzione nel tempo.
        System.out.println("[TRANSIENTE CTMC] Avvio: intervallo 0-30, passo 0.1, errore Poisson 1e-9.");
        long started = System.nanoTime();
        var probabilities = GSPNTransient.builder()
                .timePoints(0.0, 30.0, 0.1).error(1e-9).build()
                .compute(this.petrinet, this.marking);
        var solution = TransientSolution.fromArray(probabilities.second(), 0.1,
                probabilities.first(), this.marking);
        System.out.printf("[TRANSIENTE CTMC] %d stati, calcolo completato in %.3f s.%n",
                probabilities.first().size(), (System.nanoTime() - started) / 1e9);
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
        return endpointType == EndpointType.SHARED_ENDPOINTS;
    }

    private int singleEndpointNumber() {
        return endpointType == EndpointType.ENDPOINT2 ? 2 : 1;
    }

    private String rewardExpressions() {
        if (endpointType == null) {
            throw new IllegalStateException("Costruire la rete prima di calcolare le reward");
        }
        return Reward.forEndpoint(endpointType);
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
        var finalRewardSolution = getSteadyRewards(); 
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
