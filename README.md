# qesm-endpoint-segregation-study

Progetto Maven con Java 24 e dipendenza da Sirio.

## Struttura

- `src/main/java/org/example/`: punto di ingresso `Main` e classi `ServiceClass`, `Experiments`, `Platform` e `Reward`, ciascuna nel proprio file.
- `petri-nets/`: modelli Petri in formato `.xpn`.
- `pom.xml`: configurazione del progetto e dipendenze.

## Compilazione ed esecuzione

Impostare `JAVA_HOME` su un JDK 24 ed eseguire:

```shell
mvn verify
java -cp target/classes org.example.Main
```

Il codice è uno scheletro degli esperimenti: `addExperiment` restituisce il risultato ricevuto e `requirements` è attualmente `null`, in attesa della sua definizione. Il programma non stampa risultati.

