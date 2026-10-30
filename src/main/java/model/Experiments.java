package model;
import java.awt.BasicStroke;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.jfree.chart.ChartUtils;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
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
import petrinet.Endpointcondivisi;

public class Experiments {
    private ServiceClass serviceclass1, serviceclass2;
    private ServiceClassShared serviceclass;
    public int result; //non so se int è il tipo giusto
    private PetriNet petrinet;
    private Marking marking;
    private SteadyStateSolution<RewardRate> steadyRewards;
    
    public Experiments() {
        this.serviceclass1 = new ServiceClass(Constants.ARRIVAL_RATE1, Constants.SERVICE_RATE1, Constants.REQUIREMENTS);
        this.serviceclass2 = new ServiceClass(Constants.ARRIVAL_RATE2, Constants.SERVICE_RATE2, Constants.REQUIREMENTS);
        this.serviceclass = new ServiceClassShared(Constants.ARRIVAL_RATE1, Constants.ARRIVAL_RATE2, Constants.SERVICE_RATE1, Constants.SERVICE_RATE2, Constants.REQUIREMENTS);
        //this.result = result;
        this.petrinet=new PetriNet();
        this.marking=new Marking();
    }

    //secondo me qui gli va passata la service class per capire se stiamo parlando dell'endpoint 1 o 2. se si fa un if si può anche 
    //evitare di usare la funzione sotto buildPetriNetSharedEndpoint e costruire in base all'if, un oggetto di tipo endpoint condivisi o no
    public void buildPetriNetSingleEndpoint(Platform platform) {
        // Ogni configurazione deve avere una rete e una marcatura indipendenti.
        this.petrinet = new PetriNet();
        this.marking = new Marking();
        this.steadyRewards = null;
        //if qui per capire il tipo
        Endpoint1_replicas.build(this.petrinet, this.marking, this.serviceclass1, platform);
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
        Endpointcondivisi.build(this.petrinet, this.marking, this.serviceclass, platform);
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
            //buildPetriNetSingleEndpoint(p);
            buildPetriNetSharedEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void capacityEffects(int max_replica, int max_capacity){
        // Varia la capacita per replica; il numero di repliche rimane fisso.
        System.out.println("\n=== STUDIO: EFFETTO DELLA CAPACITA ===");
        for (int capacity=1; capacity<=max_capacity; capacity++){
            Platform p = new Platform(capacity, max_replica);
            //buildPetriNetSingleEndpoint(p);
            buildPetriNetSharedEndpoint(p);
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
            //buildPetriNetSingleEndpoint(p);
            buildPetriNetSharedEndpoint(p);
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
            //buildPetriNetSingleEndpoint(p);
            buildPetriNetSharedEndpoint(p);
            transientAnalysis();
            steadyStateAnalysis();
        }
    }

    public void transientAnalysis(){
        // Le reward istantanee descrivono l'evoluzione nel tempo.
        System.out.println("[TRANSIENTE] Avvio: intervallo 0-30, passo 0.02, soglia greedy 0.005.");
        RegTransient analysis = RegTransient.builder()
                .greedyPolicy(new BigDecimal("30"), new BigDecimal("0.005"))
                .timeStep(new BigDecimal("0.1")).build();

        TransientSolution<DeterministicEnablingState, Marking> solution = 
                analysis.compute(this.petrinet, this.marking);
       //var results = TransientSolution.computeRewards(false, solution, Reward.EXPRESSIONS);
       var results = TransientSolution.computeRewards(false, solution, "If(Pool==0,ArrivalRate1+ArrivalRate2,0);"+"If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)");
       //saveTransientChart(results);
       System.out.println("[TRANSIENTE] Calcolo terminato. Grafico salvato; campioni non stampati.");
       new TransientSolutionViewer(results);
    }

    private <R> void saveTransientChart(TransientSolution<R, RewardRate> results) {
        // Percorso relativo alla working directory: avviare dalla cartella del progetto.
        Path directory = Path.of("output", "grafici");
        try {
            Files.createDirectories(directory);
            String prefix = String.format("transiente-cap%d-rep%d-arr%d-srv%d-",
                    marking.getTokens("Capacity"), marking.getTokens("Replicas"),
                    marking.getTokens("ArrivalRate1"), marking.getTokens("ServiceRate1"));
            var chart = TransientSolutionViewer.solutionChart(results).getChart();
            chart.setTitle(String.format("Transiente - capacity=%d, replicas=%d, arrivalRate=%d, serviceRate=%d/100",
                    marking.getTokens("Capacity"), marking.getTokens("Replicas"),
                    marking.getTokens("ArrivalRate1"), marking.getTokens("ServiceRate1")));
            // Una serie orizzontale per reward: stesso colore del transiente, tratto diverso.
            var plot = chart.getXYPlot();
            plot.getDomainAxis().setLabel("Tempo (unita del modello)");
            plot.getRangeAxis().setLabel("Valore medio della reward");
            var references = new XYSeriesCollection();
            var referenceRenderer = new XYLineAndShapeRenderer(true, false);
            var equilibrium = getSteadyRewards().getSteadyState();
            for (int i = 0; i < results.getColumnStates().size(); i++) {
                RewardRate reward = results.getColumnStates().get(i);
                double value = equilibrium.entrySet().stream()
                        .filter(entry -> entry.getKey().toString().equals(reward.toString()))
                        .map(entry -> entry.getValue().doubleValue())
                        .findFirst().orElseThrow(() -> new IllegalStateException(
                                "Valore a regime mancante per " + reward));
                var reference = new XYSeries("Regime: " + reward);
                reference.add(0.0, value);
                reference.add(results.getTimeLimit().doubleValue(), value);
                references.addSeries(reference);
                referenceRenderer.setSeriesPaint(i, plot.getRenderer().getItemPaint(i, 0));
                referenceRenderer.setSeriesStroke(i, new BasicStroke(2.0f,
                        BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10.0f,
                        new float[] {8.0f, 6.0f}, 0.0f));
            }
            plot.setDataset(1, references);
            plot.setRenderer(1, referenceRenderer);
            // Il suffisso univoco evita di sovrascrivere i grafici delle prove precedenti.
            Path file = Files.createTempFile(directory, prefix, ".png");
            ChartUtils.saveChartAsPNG(file.toFile(), chart, 1200, 700);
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
        //steadyRewards = SteadyStateSolution.computeRewards(baseSteadySolution, Reward.EXPRESSIONS);
        steadyRewards = SteadyStateSolution.computeRewards(baseSteadySolution, "If(Pool==0,ArrivalRate1+ArrivalRate2,0);If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)");
        return steadyRewards;
    }
}
