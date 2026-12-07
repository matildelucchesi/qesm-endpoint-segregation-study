# qesm-endpoint-segregation-study

Progetto Maven con Java 24 e dipendenza da Sirio.

## Struttura

- `src/main/java/it/qesm/Main.java`: punto di ingresso, nel package `it.qesm`.
- `src/main/java/it/qesm/model/`: configurazioni, esperimenti, reward e grafici, nel package `it.qesm.model`.
- `src/main/java/it/qesm/petrinet/`: costruttori delle reti di Petri, nel package `it.qesm.petrinet`.
- `petri-nets/`: modelli Petri in formato `.xpn`.
- `pom.xml`: configurazione del progetto e dipendenze.

## Compilazione ed esecuzione

Impostare `JAVA_HOME` su un JDK 24 ed eseguire:

```shell
mvn verify
mvn dependency:copy-dependencies
java -cp "target/classes;target/dependency/*" it.qesm.Main
```

Il comando di avvio usa il separatore del classpath di Windows (`;`). Su Linux e
macOS usare `:` al suo posto. Le dipendenze sono incluse nel classpath per
consentire il caricamento di Sirio e delle altre librerie necessarie.

## Grafici degli esperimenti

Ogni analisi transiente salva un PNG in `output/grafici/`, con nome univoco che
identifica il modello, la capacità, le repliche e i tassi degli endpoint presenti.
Lo stesso layout viene mostrato nella finestra, quando è disponibile un ambiente grafico.
Con `-Djava.awt.headless=true` si generano soltanto i PNG.

Il grafico mostra il tasso medio di rifiuto e il numero medio di repliche
inattive, con curve continue e valori a regime tratteggiati. Negli studi di
throughput il PNG contiene due grafici separati, uno per rifiuto e repliche
inattive e uno per il throughput di E1 ed E2, con l'asse del tempo limitato a
0–16 (`TransientCharts.THROUGHPUT_TIME_LIMIT`). Sulla destra compaiono i parametri
effettivi della configurazione, separati per endpoint; nel modello condiviso
repliche e capacità appartengono allo stesso pool.
Il service rate effettivo è il parametro `ServiceRate` diviso per 100.

Gli studi di throughput salvano anche un PNG di confronto a regime fra gli
scenari (`confronto-throughput-...`), con solo il grafico; la tabella dei
valori viene stampata in console.

Il transiente usa `GSPNTransient` (CTMC, uniformizzazione), con intervallo
0–30, passo 0,1 e tolleranza Poisson `1e-9`. Questo motore richiede transizioni
esponenziali o immediate, come nelle reti attuali. La console riporta il numero
di stati e il tempo del calcolo transiente. L'analisi a regime usa ancora
`RegSteadyState`. La tolleranza Poisson non equivale alla precedente soglia
greedy di `RegTransient`; i risultati possono differire per approssimazione numerica.

Il layout è comune agli studi su repliche, capacità, arrival rate e service rate,
e alle analisi dirette dei modelli singolo e condiviso. Le reward vengono scelte
in base agli endpoint presenti nella rete.

