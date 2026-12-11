package it.qesm.model;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;

import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;

import it.qesm.petrinet.EndpointSegregato;
import it.qesm.petrinet.Endpointcondivisi;

public class Experiments {
    private ServiceClass serviceclass1, serviceclass2;
    private PetriNet petrinet;
    private Marking marking;
    private EndpointType endpointType;
    // Transiente e regime della rete corrente: calcolati una volta per configurazione.
    private Analysis analysis;
    // Attivo solo durante throughputEffects: aggiunge le reward di throughput.
    private boolean throughputRewards;
    // Scenario in corso negli studi di throughput: va nel titolo del grafico transiente.
    private String caseTitle;
    // Gruppo di scala dello scenario in corso: i grafici dello stesso gruppo hanno gli stessi assi.
    private String caseGroup;
    // Transienti degli studi di throughput, pubblicati insieme da publishTransientCharts.
    private final List<PendingTransient> pendingTransients = new ArrayList<>();

    /**
     * Transiente in attesa: le scale dipendono da tutti i grafici del suo gruppo, quindi il
     * grafico si costruisce solo quando il gruppo e' completo.
     */
    private record PendingTransient(String group, double rejectionMax, double throughputMax,
            BiFunction<Double, Double, TransientCharts> chart, String prefix) {
    }

    public Experiments() {
        this.serviceclass1 = new ServiceClass(Constants.ARRIVAL_RATE1, Constants.SERVICE_RATE1);
        this.serviceclass2 = new ServiceClass(Constants.ARRIVAL_RATE2, Constants.SERVICE_RATE2);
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
        this.analysis = null;

        ServiceClass selectedClass = serviceClassFor(endpoint);
        EndpointSegregato.build(petrinet, marking, endpoint.numbers().get(0), selectedClass, platform);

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
        this.analysis = null;
        this.endpointType = EndpointType.SHARED_ENDPOINTS;
        Endpointcondivisi.build(this.petrinet, this.marking, this.serviceclass1, this.serviceclass2, platform);
        System.out.printf("%n--- CONFIGURAZIONE: capacity=%d, replicas=%d, pool totale=%d ---%n",
                platform.getCapacity(), platform.getReplicas(), platform.getCapacity() * platform.getReplicas());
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

    /**
     * Studio sul pool condiviso: transiente e regime per ogni scenario, piu' il grafico di
     * confronto fra scenari. Restituisce i valori a regime, riusati dal confronto con la
     * segregazione senza ricalcolare la rete condivisa.
     */
    public List<ThroughputResult> throughputEffects(List<ThroughputScenario> cases, ExperimentType type){
        System.out.printf("%n=== STUDIO: %s ===%n", type.title().toUpperCase());
        Platform p = new Platform(Constants.MAX_CAPACITY, Constants.MAX_REPLICAS);
        List<ThroughputResult> results = new ArrayList<>();
        throughputRewards = true;
        try {
            for (ThroughputScenario scenario : cases) {
                this.serviceclass1.setArrivalRate(scenario.arrivalRate1());
                this.serviceclass2.setArrivalRate(scenario.arrivalRate2());
                this.serviceclass1.setServiceRate(scenario.serviceRate1());
                this.serviceclass2.setServiceRate(scenario.serviceRate2());
                // Carico totale offerto al pool: rho = (l1/mu1 + l2/mu2) / repliche.
                double rho = scenario.rho(p.getReplicas());
                System.out.printf("%n--- CASO: %s (rho=%.2f) ---%n", scenario.name(), rho);
                System.out.printf("Endpoint 1: arrivi=%d, servizio=%d; Endpoint 2: arrivi=%d, servizio=%d%n",
                        scenario.arrivalRate1(), scenario.serviceRate1(),
                        scenario.arrivalRate2(), scenario.serviceRate2());

                buildPetriNetSharedEndpoint(p);
                caseTitle = String.format(Locale.ROOT, "%s %s (ρ = %.2f), λ1/λ2 = %d/%d, SR1/SR2 = %d/%d",
                        type == ExperimentType.THROUGHPUT_MIX ? "mix" : "caso", scenario.name(), rho,
                        scenario.arrivalRate1(), scenario.arrivalRate2(),
                        scenario.serviceRate1(), scenario.serviceRate2());
                caseGroup = scaleGroup(scenario);
                transientAnalysis(type);
                steadyStateAnalysis();
                results.add(steadyThroughput(scenario, p.getReplicas()));
            }
        } finally {
            throughputRewards = false;
            caseTitle = null;
            caseGroup = null;
        }
        var comparison = new ThroughputComparisonChart(results, type, null);
        comparison.printTable();
        saveThroughputComparison(comparison, type,
                String.format(Locale.ROOT, "condiviso-cap%d-rep%d", p.getCapacity(), p.getReplicas()));
        return List.copyOf(results);
    }

    /**
     * Confronto fra pool condiviso e endpoint segregati con le stesse risorse totali.
     * Riceve i risultati di {@link #throughputEffects}: gli scenari si ricavano da quelli,
     * e la rete condivisa non viene ricalcolata. Per ogni scenario analizza ogni divisione
     * r1 + r2 = MAX_REPLICAS, con E1 ed E2 ciascuno sulla propria piattaforma.
     * Produce due tipi di grafico: per ogni scenario il condiviso affiancato alle divisioni,
     * e per ogni divisione il confronto fra gli scenari, con lo stesso layout del grafico
     * del pool condiviso prodotto da throughputEffects.
     */
    public void throughputEffectsSegregatedEndpoint(List<ThroughputResult> sharedResults, ExperimentType type) {
        System.out.printf("%n=== STUDIO: %s ===%n", type.title().toUpperCase());
        // Per ogni divisione (indice r1) i risultati di tutti gli scenari, con il nome originale.
        Map<Integer, List<ThroughputResult>> bySplit = new TreeMap<>();
        for (ThroughputResult sharedResult : sharedResults) {
            if (sharedResult.replicas() != Constants.MAX_REPLICAS) {
                throw new IllegalArgumentException("Il riferimento condiviso deve usare "
                        + Constants.MAX_REPLICAS + " repliche, non " + sharedResult.replicas());
            }
            ThroughputScenario scenario = sharedResult.scenario();
            this.serviceclass1.setArrivalRate(scenario.arrivalRate1());
            this.serviceclass1.setServiceRate(scenario.serviceRate1());
            this.serviceclass2.setArrivalRate(scenario.arrivalRate2());
            this.serviceclass2.setServiceRate(scenario.serviceRate2());
            System.out.printf("%n--- CASO: %s ---%n", scenario.name());
            System.out.printf("Endpoint 1: arrivi=%d, servizio=%d; Endpoint 2: arrivi=%d, servizio=%d%n",
                    scenario.arrivalRate1(), scenario.serviceRate1(),
                    scenario.arrivalRate2(), scenario.serviceRate2());

            List<ThroughputResult> results = new ArrayList<>();

            // Riferimento: il risultato condiviso gia' calcolato da throughputEffects, con
            // l'etichetta della sua barra nel confronto.
            results.add(sharedResult.withLabel("Condiviso"));

            // Segregato: ogni divisione delle repliche, ogni endpoint analizzato subito dopo
            // averlo costruito (la costruzione successiva sostituisce rete e marcatura).
            for (int r1 = 1; r1 < Constants.MAX_REPLICAS; r1++) {
                int r2 = Constants.MAX_REPLICAS - r1;
                EndpointSteady e1 = segregatedEndpoint(EndpointType.ENDPOINT1, scenario, r1, r2);
                EndpointSteady e2 = segregatedEndpoint(EndpointType.ENDPOINT2, scenario, r1, r2);
                segregatedTransient(scenario, r1, r2, e1, e2);

                double x1 = e1.throughput();
                double x2 = e2.throughput();
                // Rifiuto complessivo del microservizio; quello per endpoint e' in rejected1/rejected2.
                double rejection = (e1.rejectionRate() + e2.rejectionRate())
                        / (scenario.arrivalRate1() + scenario.arrivalRate2());
                System.out.printf("%n[REGIME] Segregato %d/%d: P rifiuto E1 = %.4f, E2 = %.4f%n",
                        r1, r2, e1.rejectionRate() / scenario.arrivalRate1(),
                        e2.rejectionRate() / scenario.arrivalRate2());
                System.out.printf("[REGIME] Throughput E1 = %.4f, E2 = %.4f, totale = %.4f%n",
                        x1, x2, x1 + x2);
                var segregated = new ThroughputResult(scenario.name(), scenario, Constants.MAX_REPLICAS,
                        rejection, x1, x2, e1.busy(), e2.busy(), e1.idle() + e2.idle());
                results.add(segregated.withLabel("Segregato " + r1 + "/" + r2));
                bySplit.computeIfAbsent(r1, key -> new ArrayList<>()).add(segregated);
            }

            // Tutte le barre hanno lo stesso traffico: il sottotitolo indica il caso.
            String comparisonTitle = String.format(Locale.ROOT,
                    "caso %s (ρ = %.2f), λ1/λ2 = %d/%d, SR1/SR2 = %d/%d, %d repliche in totale",
                    scenario.name(), sharedResult.rho(),
                    scenario.arrivalRate1(), scenario.arrivalRate2(),
                    scenario.serviceRate1(), scenario.serviceRate2(), Constants.MAX_REPLICAS);
            var comparison = new ThroughputComparisonChart(results, type, comparisonTitle);
            comparison.printTable();
            saveThroughputComparison(comparison, type, String.format(Locale.ROOT, "%s-cap%d-rep%d",
                    fileSafe(scenario.name()), Constants.MAX_CAPACITY, Constants.MAX_REPLICAS));
        }

        // Un grafico per divisione: le barre sono gli scenari, come nel grafico del condiviso.
        for (var split : bySplit.entrySet()) {
            int r1 = split.getKey();
            int r2 = Constants.MAX_REPLICAS - r1;
            String splitTitle = String.format(Locale.ROOT,
                    "divisione %d/%d (E1 con %d %s, E2 con %d %s)",
                    r1, r2, r1, r1 == 1 ? "replica" : "repliche", r2, r2 == 1 ? "replica" : "repliche");
            var chart = new ThroughputComparisonChart(split.getValue(),
                    ExperimentType.SEGREGATED_SCENARIOS, splitTitle);
            chart.printTable();
            saveThroughputComparison(chart, ExperimentType.SEGREGATED_SCENARIOS,
                    String.format(Locale.ROOT, "divisione-%d-%d-cap%d-rep%d",
                            r1, r2, Constants.MAX_CAPACITY, Constants.MAX_REPLICAS));
        }
    }

    /** Valori a regime di un endpoint analizzato da solo (assetto segregato). */
    private record EndpointSteady(double throughput, double rejectionRate, double busy, double idle,
            Analysis transientCurves) {
    }

    /**
     * Costruisce e analizza un endpoint isolato della divisione r1/r2: transiente con grafico,
     * poi valori a regime. Il throughput dalla reward deve coincidere con lambda - tasso di rifiuto.
     */
    private EndpointSteady segregatedEndpoint(EndpointType endpoint, ThroughputScenario scenario,
            int r1, int r2) {
        int number = endpoint == EndpointType.ENDPOINT1 ? 1 : 2;
        int replicas = number == 1 ? r1 : r2;
        int arrivals = number == 1 ? scenario.arrivalRate1() : scenario.arrivalRate2();
        int service = number == 1 ? scenario.serviceRate1() : scenario.serviceRate2();
        // Carico per replica dell'endpoint isolato: rho_i = (lambda_i / mu_i) / r_i.
        double rho = arrivals * 100.0 / service / replicas;
        throughputRewards = true;
        System.out.printf(Locale.ROOT, "[SEGREGATO] E%d con %d %s (divisione %d/%d), rho%d = %.2f%n",
                number, replicas, replicas == 1 ? "replica" : "repliche", r1, r2, number, rho);
        try {
            buildPetriNetSingleEndpoint(new Platform(Constants.MAX_CAPACITY, replicas), endpoint);
            var curves = getAnalysis();
            double rejectionRate = steadyValue(RewardKind.REJECTION);
            double throughput = steadyValue(number == 1 ? RewardKind.THROUGHPUT1 : RewardKind.THROUGHPUT2);
            if (Math.abs(throughput - (arrivals - rejectionRate)) > 1e-6) {
                System.out.printf("[REGIME] ATTENZIONE: throughput E%d = %.6f diverso da lambda - rifiuto = %.6f%n",
                        number, throughput, arrivals - rejectionRate);
            }
            double busy = steadyValue(number == 1 ? RewardKind.BUSY1 : RewardKind.BUSY2);
            double idle = steadyValue(RewardKind.IDLE);
            if (Math.abs(busy + idle - replicas) > 1e-6) {
                System.out.printf("[REGIME] ATTENZIONE: E%d occupate + inattive = %.6f diverso da %d repliche%n",
                        number, busy + idle, replicas);
            }
            return new EndpointSteady(throughput, rejectionRate, busy, idle, curves);
        } finally {
            throughputRewards = false;
        }
    }

    /** E1 ed E2 della stessa divisione in un unico grafico del transiente, pubblicato poi. */
    private void segregatedTransient(ThroughputScenario scenario, int r1, int r2,
            EndpointSteady e1, EndpointSteady e2) {
        double rho = scenario.rho(r1 + r2);
        String title = String.format(Locale.ROOT,
                "divisione %d/%d, caso %s (ρ = %.2f), λ1/λ2 = %d/%d, SR1/SR2 = %d/%d",
                r1, r2, scenario.name(), rho, scenario.arrivalRate1(), scenario.arrivalRate2(),
                scenario.serviceRate1(), scenario.serviceRate2());
        Analysis a1 = e1.transientCurves();
        Analysis a2 = e2.transientCurves();
        var curves = ThroughputCurves.segregated(a1, a2);
        pendingTransients.add(new PendingTransient(scaleGroup(scenario),
                curves.rejectionMax(), curves.throughputMax(),
                (rejection, throughput) -> TransientCharts.segregated(a1, a2, title, rejection, throughput),
                String.format(Locale.ROOT, "transiente-%s-divisione-%d-%d-%s-cap%d",
                        ExperimentType.SEGREGATED_SCENARIOS.fileLabel(), r1, r2, fileSafe(scenario.name()),
                        Constants.MAX_CAPACITY)));
    }

    /**
     * Gruppo di scala: i grafici con lo stesso carico totale (stesso rho sulle repliche massime)
     * hanno gli stessi assi. Cosi' condiviso e divisioni dello stesso scenario si confrontano
     * direttamente, e il caso Alto ha la scala dei mix, tutti con rho = 5.
     */
    private static String scaleGroup(ThroughputScenario scenario) {
        return String.format(Locale.ROOT, "%.2f", scenario.rho(Constants.MAX_REPLICAS));
    }

    /**
     * Pubblica i transienti degli studi di throughput, con assi uguali per i grafici dello
     * stesso gruppo: il limite e' il valore piu' alto del gruppo piu' il 5%. Va chiamato dopo
     * tutti gli studi di throughput; le repliche occupate vanno sempre da 0 alle repliche totali.
     */
    public void publishTransientCharts() {
        Map<String, double[]> maxima = new LinkedHashMap<>();
        for (var pending : pendingTransients) {
            double[] max = maxima.computeIfAbsent(pending.group(), key -> new double[2]);
            max[0] = Math.max(max[0], pending.rejectionMax());
            max[1] = Math.max(max[1], pending.throughputMax());
        }
        maxima.forEach((group, max) -> System.out.printf(Locale.ROOT,
                "[GRAFICO] Scala per rho = %s: rifiuto 0-%.2f, throughput 0-%.2f%n",
                group, upper(max[0]), upper(max[1])));
        for (var pending : pendingTransients) {
            double[] max = maxima.get(pending.group());
            pending.chart().apply(upper(max[0]), upper(max[1])).publish(pending.prefix());
        }
        pendingTransients.clear();
    }

    private static double upper(double max) {
        return max > 0 ? max * 1.05 : 1;
    }

    private static String fileSafe(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }

    /**
     * Throughput a regime dalle reward, confrontato con X_i = lambda_i * (1 - P(Pool==0)):
     * uno scostamento oltre l'errore numerico indica un problema nelle reward o nella rete.
     */
    private ThroughputResult steadyThroughput(ThroughputScenario scenario, int replicas) {
        double totalArrivals = scenario.arrivalRate1() + scenario.arrivalRate2();
        double rejectionProbability = steadyValue(RewardKind.REJECTION) / totalArrivals;
        double x1 = steadyValue(RewardKind.THROUGHPUT1);
        double x2 = steadyValue(RewardKind.THROUGHPUT2);
        double expected1 = scenario.arrivalRate1() * (1 - rejectionProbability);
        double expected2 = scenario.arrivalRate2() * (1 - rejectionProbability);
        System.out.printf("[REGIME] Probabilita di rifiuto = %.4f%n", rejectionProbability);
        System.out.printf("[REGIME] Throughput E1 = %.4f (atteso %.4f), E2 = %.4f (atteso %.4f), totale = %.4f%n",
                x1, expected1, x2, expected2, x1 + x2);
        if (Math.abs(x1 - expected1) > 1e-6 || Math.abs(x2 - expected2) > 1e-6) {
            System.out.println("[REGIME] ATTENZIONE: throughput diverso da lambda * (1 - P rifiuto).");
        }
        // Repliche occupate lette dalla rete, con il vincolo occupate + inattive = repliche totali.
        double busy1 = steadyValue(RewardKind.BUSY1);
        double busy2 = steadyValue(RewardKind.BUSY2);
        double idle = steadyValue(RewardKind.IDLE);
        System.out.printf("[REGIME] Repliche occupate E1 = %.4f, E2 = %.4f, inattive = %.4f, somma = %.4f (repliche = %d)%n",
                busy1, busy2, idle, busy1 + busy2 + idle, replicas);
        if (Math.abs(busy1 + busy2 + idle - replicas) > 1e-6) {
            System.out.println("[REGIME] ATTENZIONE: occupate + inattive diverso dal numero di repliche.");
        }
        return new ThroughputResult(scenario.name(), scenario, replicas, rejectionProbability,
                x1, x2, busy1, busy2, idle);
    }

    private double steadyValue(RewardKind kind) {
        return getAnalysis().steady(kind);
    }

    private void saveThroughputComparison(ThroughputComparisonChart chart, ExperimentType type, String label) {
        chart.publish(String.format("confronto-%s-%s", type.fileLabel(), label));
    }

    public void transientAnalysis(ExperimentType experimentType) {
        // Le reward istantanee descrivono l'evoluzione nel tempo.
        Analysis current = getAnalysis();
        String prefix = transientPrefix(experimentType);
        if (caseTitle == null) {
            new TransientCharts(current, experimentType).publish(prefix);
            return;
        }
        // Studio di throughput: il grafico aspetta le scale del suo gruppo.
        String title = caseTitle;
        var curves = ThroughputCurves.shared(current);
        pendingTransients.add(new PendingTransient(caseGroup, curves.rejectionMax(), curves.throughputMax(),
                (rejection, throughput) -> TransientCharts.shared(current, experimentType, title,
                        rejection, throughput),
                prefix));
    }

    private boolean isSharedEndpoint() {
        return endpointType == EndpointType.SHARED_ENDPOINTS;
    }

    private int singleEndpointNumber() {
        return endpointType == EndpointType.ENDPOINT2 ? 2 : 1;
    }

    private Map<RewardKind, String> rewards() {
        if (endpointType == null) {
            throw new IllegalStateException("Costruire la rete prima di calcolare le reward");
        }
        return Reward.of(endpointType, throughputRewards);
    }

    private String transientPrefix(ExperimentType experimentType) {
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
        return prefix;
    }

    public void steadyStateAnalysis() {
        // Questi sono valori medi nel lungo periodo, non campioni del transiente.
        getAnalysis().curves().forEach((kind, curve) ->
                System.out.printf(Locale.ROOT, "[REGIME] %s = %.6f%n", kind.label(), curve.regime()));
        System.out.println("[REGIME] Calcolo terminato. Fine configurazione.");
    }

    private Analysis getAnalysis() {
        // Riutilizza il risultato per il grafico e la stampa della stessa configurazione.
        if (analysis == null) {
            analysis = Analysis.of(endpointType, petrinet, marking, rewards());
        }
        return analysis;
    }
}
