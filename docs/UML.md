# Diagramma UML delle classi

## Versione per la relazione

![Diagramma UML per la relazione](uml-relazione.png)

Versione ridotta ([uml-relazione.svg](uml-relazione.svg)): le classi del modello in tre blocchi
(parametri → reti di Petri e reward → esperimenti e risultati). Sono stati omessi `Main`,
`Constants`, gli enum di configurazione (`EndpointType`, `ExperimentType`), `Curve`,
`EndpointSteady`, getter e helper privati e le classi dei grafici.
λ è il tasso di arrivo, SR il tasso di servizio in centesimi (μ = SR/100).

## Versione completa (riferimento del codice)

![Diagramma UML delle classi](uml.png)

Il disegno è in [uml.svg](uml.svg) (vettoriale) e [uml.png](uml.png); sotto c'è lo stesso
diagramma in formato Mermaid.

Struttura del codice in `src/main/java/it/qesm`. Sono riportati i campi e i metodi principali;
gli helper privati di disegno sono omessi. I tipi di Sirio (`PetriNet`, `Marking`) e di
Swing/JFreeChart sono esterni al progetto. Le classi dei grafici (`ChartPanel`,
`TransientCharts`, `ThroughputComparisonChart`) sono omesse: sono solo presentazione.

```mermaid
classDiagram
    direction LR

    %% ===== Punto di ingresso =====
    class Main {
        +main(String[] args)$
    }

    %% ===== Configurazione =====
    class Constants {
        <<utility>>
        +MAX_REPLICAS$ int
        +MAX_CAPACITY$ int
        +ARRIVAL_RATE1$ int
        +ARRIVAL_RATE2$ int
        +SERVICE_RATE1$ int
        +SERVICE_RATE2$ int
    }

    class EndpointType {
        <<enumeration>>
        ENDPOINT1
        ENDPOINT2
        SHARED_ENDPOINTS
        +numbers() List~Integer~
        +single(int endpoint)$ EndpointType
    }

    class ExperimentType {
        <<enumeration>>
        REPLICAS
        CAPACITY
        ARRIVAL_RATE
        SERVICE_RATE
        THROUGHPUT_LOAD
        THROUGHPUT_MIX
        SEGREGATION
        SEGREGATED_SCENARIOS
        +title() String
        +fileLabel() String
    }

    class ServiceClass {
        -int arrivalRate
        -int serviceRate
        +getArrivalRate() int
        +setArrivalRate(int)
        +getServiceRate() int
        +setServiceRate(int)
    }

    class Platform {
        -int capacity
        -int replicas
        +getCapacity() int
        +getReplicas() int
    }

    %% ===== Scenari e risultati =====
    class ThroughputScenario {
        <<record>>
        +String name
        +int arrivalRate1
        +int serviceRate1
        +int arrivalRate2
        +int serviceRate2
        +LOAD_CASES$ List~ThroughputScenario~
        +MIX_CASES$ List~ThroughputScenario~
        +rho(int replicas) double
    }

    class ThroughputResult {
        <<record>>
        +String label
        +ThroughputScenario scenario
        +int replicas
        +double rejectionProbability
        +double x1
        +double x2
        +double busy1
        +double busy2
        +double idle
        +withLabel(String) ThroughputResult
        +rejected1() double
        +rejected2() double
        +rho() double
    }

    %% ===== Reward e analisi =====
    class RewardKind {
        <<enumeration>>
        REJECTION
        IDLE
        THROUGHPUT1
        THROUGHPUT2
        BUSY1
        BUSY2
        +throughput(int endpoint)$ RewardKind
        +busy(int endpoint)$ RewardKind
        +isBusy() boolean
        +isThroughput() boolean
        +label() String
        +shortLabel() String
        +color() Color
    }

    class Reward {
        <<utility>>
        +of(EndpointType, boolean throughput)$ Map
    }

    class Analysis {
        <<record>>
        +EndpointType endpoint
        +Marking marking
        +Map curves
        +double step
        +double timeLimit
        +of(EndpointType, PetriNet, Marking, Map rewards)$ Analysis
        +curve(RewardKind) Curve
        +steady(RewardKind) double
    }

    class Curve {
        <<record>>
        +String label
        +String shortLabel
        +Color color
        +boolean throughput
        +double[] values
        +double regime
        +plus(Curve, String, String, Color) Curve
    }

    %% ===== Esperimenti =====
    class Experiments {
        -ServiceClass serviceclass1
        -ServiceClass serviceclass2
        -PetriNet petrinet
        -Marking marking
        -EndpointType endpointType
        -Analysis analysis
        -boolean throughputRewards
        -String caseTitle
        +buildPetriNet(Platform, EndpointType)
        +buildPetriNetSingleEndpoint(Platform, EndpointType)
        +buildPetriNetSharedEndpoint(Platform)
        +replicaEffects(...)
        +capacityEffects(...)
        +arrivalRateEffects(...)
        +serviceRateEffects(...)
        +arrivalRateBothEffects(...)
        +serviceRateBothEffects(...)
        +throughputEffects(List~ThroughputScenario~, ExperimentType) List~ThroughputResult~
        +throughputEffectsSegregatedEndpoint(List~ThroughputResult~, ExperimentType)
        +transientAnalysis(ExperimentType)
        +steadyStateAnalysis()
        -getAnalysis() Analysis
        -rewards() Map
        -segregatedEndpoint(EndpointType, ThroughputScenario, int r1, int r2) EndpointSteady
        -segregatedTransient(ThroughputScenario, int r1, int r2, EndpointSteady, EndpointSteady)$
        -steadyThroughput(ThroughputScenario, int replicas) ThroughputResult
        -steadyValue(RewardKind) double
    }

    class EndpointSteady {
        <<record>>
        +double throughput
        +double rejectionRate
        +double busy
        +double idle
        +Analysis transientCurves
    }

    %% ===== Reti di Petri =====
    class EndpointSegregato {
        <<utility>>
        +build(PetriNet, Marking, int endpoint, ServiceClass, Platform)$
    }
    class Endpointcondivisi {
        <<utility>>
        +build(PetriNet, Marking, ServiceClass s1, ServiceClass s2, Platform)$
    }

    %% ===== Relazioni =====
    Main ..> Experiments : esegue gli studi
    Main ..> ThroughputScenario : LOAD_CASES, MIX_CASES

    Experiments "1" *-- "2" ServiceClass : serviceclass1, serviceclass2
    Experiments ..> Platform : crea
    Experiments ..> EndpointSegregato : build
    Experiments ..> Endpointcondivisi : build
    Experiments ..> Reward : reward della rete
    Experiments --> Analysis : rete corrente
    Experiments --> EndpointType
    Experiments +-- EndpointSteady : record interno
    EndpointSteady --> Analysis
    Experiments ..> ThroughputResult : produce

    Reward ..> RewardKind
    Reward ..> EndpointType
    Analysis --> EndpointType
    Analysis "1" *-- "*" Curve : una per RewardKind
    Curve ..> RewardKind : of
    ThroughputResult --> ThroughputScenario

    EndpointSegregato ..> ServiceClass
    EndpointSegregato ..> Platform
    Endpointcondivisi ..> ServiceClass
    Endpointcondivisi ..> Platform

```

## Flusso principale

1. `Main` lancia `throughputEffects` sugli scenari di carico e di mix, poi
   `throughputEffectsSegregatedEndpoint` riusando i risultati del carico.
2. Ogni configurazione segue lo stesso schema: `buildPetriNet...` costruisce la rete
   (`Endpointcondivisi` oppure `EndpointSegregato`) e azzera l'analisi; `transientAnalysis` e
   `steadyStateAnalysis` usano `getAnalysis()`, che la calcola una volta con `Analysis.of` e le
   reward di `Reward.of` (una mappa `RewardKind` -> espressione).
3. I valori a regime diventano `ThroughputResult`; risultati e curve vengono poi disegnati dalle
   classi dei grafici (non mostrate) e salvati in `output/grafici`.
4. Gli studi di sensibilita' (`replicaEffects`, ...) non sono lanciati da `Main` ma restano
   disponibili, con le sole reward di rifiuto e repliche inattive.
