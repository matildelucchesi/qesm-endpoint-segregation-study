from pathlib import Path
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, PageBreak, Table, TableStyle
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'output/pdf/research-questions-piano-esperimenti.pdf'
OUT.parent.mkdir(parents=True, exist_ok=True)
styles = getSampleStyleSheet()
styles.add(ParagraphStyle(name='TitleCustom', fontName='Helvetica-Bold', fontSize=25, leading=30, textColor=colors.HexColor('#15354b'), spaceAfter=18))
styles.add(ParagraphStyle(name='LeadCustom', fontName='Helvetica', fontSize=12, leading=18, spaceAfter=16))
styles['BodyText'].fontSize=10.5
styles['BodyText'].leading=15
styles['BodyText'].spaceAfter=9
styles['Heading2'].textColor=colors.HexColor('#167a83')
styles['Heading2'].spaceBefore=13
styles['Heading2'].spaceAfter=8
styles.add(ParagraphStyle(name='SmallCustom', fontSize=9, leading=13, spaceAfter=8))
story=[]
def p(s, style='BodyText'): story.append(Paragraph(s,styles[style]))
def h(s): p(s,'Heading2')
def page(k,title,lead):
    if story: story.append(PageBreak())
    p(k.upper(),'Heading2'); p(title,'TitleCustom'); p(lead,'LeadCustom')
def item(label,text): p('<b>'+label+'</b> '+text)
def table(rows,widths):
    cells=[[Paragraph(c,styles['SmallCustom']) for c in row] for row in rows]
    t=Table(cells,colWidths=widths,hAlign='LEFT')
    t.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),colors.HexColor('#e6f0f2')),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),8),('RIGHTPADDING',(0,0),(-1,-1),8),('TOPPADDING',(0,0),(-1,-1),8),('BOTTOMPADDING',(0,0),(-1,-1),6),('LINEBELOW',(0,0),(-1,0),0.7,colors.HexColor('#167a83')),('LINEBELOW',(0,1),(-1,-1),0.3,colors.HexColor('#d5dfe3'))]))
    story.append(t)

page('Piano di ricerca | 30 ottobre 2026','Endpoint condivisi e segregati','Research questions, disegno sperimentale e indicazioni operative per il progetto qesm-endpoint-segregation-study.')
p('Obiettivo centrale: determinare quando la condivisione delle risorse migliora l’efficienza e quando la segregazione offre un isolamento utile. Le domande seguenti sono proposte di ricerca: ipotesi e benefici attesi devono essere verificati, non sono risultati acquisiti.')
h('Collegamento con la repository di riferimento')
p('QuantitativeEvaluationWithOris propone analisi transienti e a regime di reti di Petri e un dimensionamento del pool basato sul rifiuto o su una combinazione di rifiuto e risorse inutilizzate. Il presente piano adatta quel metodo al confronto tra due endpoint. Riferimenti e file sono elencati a pagina 7.')
h('Metriche comuni e significato')
table([['Metrica','Definizione operativa'],['Probabilità di rifiuto B_i','Quota delle richieste dell’endpoint i che non vengono ammesse. A regime, con arrivi Poisson indipendenti e ammissione su Pool, B_i = P(Pool=0).'],['Tasso di rifiuto l_i','Richieste rifiutate per unità di tempo: l_i = lambda_i B_i. Non è una percentuale.'],['Throughput X_i','Richieste completate per unità di tempo. A regime, senza perdite dopo l’ammissione: X_i = lambda_i (1-B_i).'],['Utilizzo U','Nel modello condiviso: E[min(R,N)] / R, con R repliche e N=AtService1+AtService2.'],['Tempo medio W_i','A regime: W_i = E[N_i] / X_i per X_i > 0. Riguarda le richieste ammesse; è tempo totale nel sistema, non solo servizio.']],[135,350])
p('Nel codice il tasso effettivo di servizio è ServiceRate_i/100. La capacità totale di ammissione è K=Capacity × Replicas: comprende le richieste presenti, non soltanto eventuali richieste in attesa.','SmallCustom')

page('RQ1 | Domanda principale','Condividere o segregare?','A parità di risorse complessive, come cambiano rifiuti, utilizzo e tempi medi passando da pool separati a un pool condiviso?')
h('Perché studiarla')
p('La condivisione può utilizzare risorse che rimarrebbero inattive in un pool separato; la segregazione può proteggere un endpoint dal carico dell’altro. Il confronto deve quantificare entrambi gli effetti, evitando di usare soltanto una media aggregata.')
h('Disegno consigliato')
item('Architetture.', 'Un pool condiviso con R repliche contro due pool segregati con R1+R2=R. Mantenere anche K1+K2=K e gli stessi lambda_i e mu_i. Nel modello attuale, una capacità per replica comune permette di conservare K scegliendo le quote di repliche.')
item('Fattori.', 'Carico totale, ripartizione del traffico e rapporto tra tempi medi di servizio. Provare quote di traffico 20/80, 50/50 e 80/20; confrontare servizi omogenei ed eterogenei.')
item('Carico normalizzato.', 'Usare a=lambda1/mu1+lambda2/mu2 e rho=a/R per costruire scenari sotto, vicino e sopra rho=1, ad esempio 0,5; 0,8; 1,0; 1,2; 1,5. Con capacità finita rho=1 è un riferimento di carico, non una soglia di instabilità.')
h('Risultati da raccogliere')
p('B1, B2, X1, X2, W1, W2, utilizzo complessivo e repliche inattive. Per i pool separati, calcolare l’utilizzo totale come rapporto tra risorse occupate complessive e R, non come media semplice di percentuali con denominatori diversi.')
h('Grafici e interpretazione')
p('Tracciare la differenza condiviso meno segregato per B_i e W_i in funzione del carico, con pannelli distinti per lo sbilanciamento. Valori negativi indicano una riduzione della metrica. Mostrare anche un grafico utilizzo-rifiuto per evidenziare i compromessi.')
item('Ipotesi da verificare.', 'Il vantaggio del pooling potrebbe crescere con lo sbilanciamento, mentre la segregazione potrebbe proteggere l’endpoint meno carico. Nel modello specifico l’esito dipende anche dalla disciplina di condivisione del servizio.')
item('Controllo essenziale.', 'Il riferimento segregato deve includere entrambi gli endpoint. Confrontare il pool condiviso con il solo endpoint 1 non garantisce parità di risorse e traffico.')

page('RQ2 | Isolamento','Quanto pesa il vicino?','Mantenendo costante il traffico dell’endpoint 1, quanto cambiano le sue prestazioni quando aumenta il traffico dell’endpoint 2?')
h('Disegno consigliato')
item('Variare.', 'lambda2 da un valore basso a uno che porta il sistema in forte contesa. Tenere fissi lambda1, mu1, mu2, repliche e capacità. Ripetere invertendo gli endpoint e con diversi rapporti mu1/mu2.')
item('Confrontare.', 'Pool condiviso e pool segregati con allocazione fissa per tutta la prova. Riassegnare le repliche tra i punti cambierebbe la politica e renderebbe meno chiaro l’effetto di interferenza.')
item('Misurare.', 'B1, X1 e W1; riportare anche le metriche dell’endpoint 2. Quantificare il degrado rispetto al primo valore di lambda2 con differenze assolute e, se il riferimento è positivo, variazioni percentuali.')
h('Un vincolo importante del modello attuale')
p('Nel pool condiviso entrambe le classi sono rifiutate sulla stessa condizione Pool==0. Con gli arrivi Poisson indipendenti del modello, a regime entrambe osservano la stessa probabilità di blocco: B1=B2. I tassi di rifiuto lambda1 B1 e lambda2 B2 possono invece differire.')
p('Non impostare quindi questa RQ soltanto sulla differenza tra probabilità di rifiuto dei due endpoint nel pool condiviso. I tempi medi e il throughput per classe aiutano a descrivere l’effetto del carico e dei diversi tassi di servizio.')
h('Grafico consigliato')
p('Tre pannelli con lambda2 sull’asse orizzontale: B1, X1 e W1. In ogni pannello, una curva per architettura. Nel modello segregato senza altre risorse condivise ci si attende che la curva dell’endpoint 1 resti costante: è anche un utile controllo del modello.')
h('Limiti e possibili estensioni')
p('La condivisione attuale assegna la velocità di completamento in proporzione alle richieste presenti per classe. Il modello aggregato non rappresenta esplicitamente una coda FCFS con identità e ordine delle richieste. Per studiare priorità, quote riservate o quantili di latenza occorre un modello o una simulazione adeguata.')

page('RQ3 | Meccanismi','Repliche o capacità?','Quanto è efficace aumentare il parallelismo di servizio rispetto all’aumento del numero massimo di richieste ammesse?')
h('Separare gli effetti')
p('Aumentando Replicas a Capacity fissa si modificano sia il parallelismo sia K=Capacity × Replicas. Per attribuire correttamente i benefici, distinguere tre studi.')
table([['Studio','Variare','Controllare'],['Capacità di ammissione','Capacity, ad esempio 1-5','Repliche R, arrivi e servizi fissi'],['Parallelismo','Replicas','K fisso; usare combinazioni intere compatibili'],['Dimensionamento complessivo','Replicas','Capacity per replica fissa; K cresce con R']],[135,160,190])
h('Come svolgere lo studio')
p('Eseguire prima lo sweep di capacità per un numero fisso di repliche. Eseguire poi lo sweep di parallelismo scegliendo, per esempio, K=12 e R=1, 2, 3, 4 con Capacity=12/R. Questi valori sono un esempio di disegno controllato, non un requisito del sistema reale.')
p('Ripetere ogni studio con carico basso, vicino alla saturazione e alto; mantenere uguale il traffico offerto tra le configurazioni confrontate. Nello studio segregato dichiarare anche come si ripartiscono R e K tra le classi.')
h('Metriche e grafici')
p('Misurare B_i, X_i, W_i, numero medio di richieste e utilizzo. Affiancare una curva di rifiuto e una di tempo medio; usare una mappa capacità-repliche per riassumere il dimensionamento complessivo.')
item('Ipotesi da verificare.', 'Una maggiore capacità potrebbe ridurre i rifiuti aumentando la permanenza media, mentre più repliche aumentano la capacità di servizio. A carico elevato la capacità di ammissione potrebbe offrire benefici marginali ridotti sul throughput.')
h('Indicazione terminologica')
p('Nel codice AtService conta le richieste ammesse presenti, anche quando superano il numero di repliche. Non interpretare automaticamente E[AtService] come numero di server occupati. Per il totale delle risorse occupate usare E[min(R,N)].')

page('RQ4 | Dimensionamento','Qual è la configurazione minima?','Qual è il numero minimo di repliche che soddisfa un obiettivo di rifiuto e un limite sul tempo medio per ciascun endpoint?')
h('Obiettivi espliciti')
p('Definire prima dell’esperimento i vincoli B_i ≤ b_i e W_i ≤ w_i. Una probabilità di rifiuto dell’1% è una possibile soglia esemplificativa: i limiti effettivi devono derivare dai requisiti del servizio e usare le unità temporali del modello.')
h('Procedura consigliata')
item('1. Enumerare.', 'Generare combinazioni di R, Capacity e, per la segregazione, ripartizioni R1/R2. Iniziare con una griglia piccola, ampliandola se non contiene configurazioni ammissibili.')
item('2. Valutare.', 'Calcolare le metriche a regime per ogni scenario di traffico e scartare le configurazioni che violano almeno un vincolo. Se nessuna passa, riportarlo senza scegliere comunque una configurazione.')
item('3. Selezionare.', 'Minimizzare R tra le configurazioni ammissibili. Dichiarare un criterio secondario per i pareggi, ad esempio K minimo, oppure un costo esplicito C=cR R+cK K con coefficienti motivati.')
item('4. Verificare.', 'Controllare la soluzione e i punti vicini con impostazioni numeriche più accurate. Ripetere su scenari di carico diversi; distinguere una soluzione per scenario da una robusta a tutti gli scenari scelti.')
h('Compromesso tra servizio e risorse')
p('La repository di riferimento somma rifiuto e risorse inutilizzate con pesi. Per il tuo studio partirei invece dai vincoli e da una frontiera di Pareto tra costo, rifiuto e tempo medio. Una somma pesata è appropriata se le metriche sono normalizzate e i pesi dichiarati, oppure espressi in costi confrontabili.')
h('Output consigliato')
p('Mappa repliche-capacità con le configurazioni ammissibili evidenziate; tabella della migliore configurazione per carico e architettura; grafico del numero minimo di repliche rispetto al traffico.')
item('Conclusione che la RQ deve consentire.', 'Indicare quanto costa rispettare i requisiti con ciascuna architettura e in quali scenari il vantaggio cambia. Evitare di chiamare ottimale una soluzione fuori dalla griglia effettivamente esplorata.')

page('RQ5 | Transiente','Il regime racconta tutto?','Configurazioni con prestazioni simili a regime possono avere costi iniziali o tempi di assestamento significativamente diversi?')
h('Esperimenti consigliati')
p('Partire dallo stato vuoto e confrontare le architetture con le stesse condizioni iniziali equivalenti. Aggiungere uno stato iniziale carico coerente con gli invarianti della rete; l’inizializzatore t0 attuale va verificato perché ripristina Pool=Replicas × Capacity e potrebbe rendere incoerente una marcatura precaricata.')
p('Per studiare picchi o variazioni improvvise del traffico serve introdurre esplicitamente il cambiamento di carico. Ripetere analisi a tassi costanti differenti non equivale a simulare uno scalino nello stesso processo.')
h('Metriche nel periodo [0,T]')
item('Rifiuti attesi.', 'L_i(T) = integrale da 0 a T di l_i(t) dt. Integrare il tasso medio di rifiuto; non confonderlo con una probabilità cumulativa.')
item('Inattività accumulata.', 'I(T) = integrale da 0 a T di E[max(R-N(t),0)] dt, in repliche × tempo.')
item('Assestamento osservato.', 'Primo campione dopo il quale |r(t)-r_inf| resta entro eps_abs + eps_rel |r_inf| per tutti i campioni successivi fino a T. Se non accade, riportare >T. Il controllo su un orizzonte finito non prova la permanenza nella banda per tutto il futuro.')
h('Come leggere e presentare i grafici')
p('Nei 16 PNG esaminati si osserva una tendenza all’appiattimento; alcuni a t=30 sono ancora distanti dal regime. Una curva visivamente piatta non dimostra che il regime sia stato raggiunto. Separare le metriche in pannelli evita che una scala ampia nasconda variazioni piccole; per confronti tra configurazioni usare una curva per configurazione e una metrica per pannello.')
p('Il salvataggio PNG è stato riattivato. Il grafico originale è accompagnato da un pannello inferiore logaritmico di |r(t)-r_inf| quando almeno una serie presenta uno scarto successivo almeno 10 volte inferiore al massimo precedente significativo. Gli zeri sono omessi, i colori restano coerenti e l’asse temporale è condiviso. La finestra interattiva è invariata.')
p('Il criterio automatico serve a mostrare il dettaglio, non certifica convergenza o monotonia: anche un passaggio vicino al valore di regime può attivarlo. La soglia floating point nel codice non misura l’errore dell’analisi Sirio. Zoom e curve cumulative completano la lettura.','SmallCustom')

page('Esecuzione e fonti','Un piano verificabile','Priorità: RQ1 come domanda centrale, RQ2 per spiegare l’isolamento, RQ4 per ricavare una decisione di dimensionamento. RQ3 e RQ5 completano l’interpretazione.')
h('Controlli preliminari sul codice locale')
p('<b>Sweep condivisi:</b> arrivalRateEffects e serviceRateEffects modificano serviceclass1, ma buildPetriNetSharedEndpoint usa l’oggetto distinto serviceclass. Correggere il collegamento prima di interpretare gli sweep; registrare i parametri effettivamente inseriti nella marcatura.')
p('<b>Reward per modello:</b> le espressioni attuali in transientAnalysis e getSteadyRewards citano AtService2 e ArrivalRate2. Per il modello singolo selezionare espressioni compatibili con i suoi posti. Aggiungere reward per classe e verificare bilancio ingressi-uscite a regime e invarianti di capacità.')
h('Sequenza operativa consigliata')
p('1. Verificare pochi casi semplici e simmetrici. 2. Eseguire lo screening a regime sull’intera griglia. 3. Raffinare i punti vicini ai vincoli o dove cambia il vantaggio tra architetture. 4. Applicare l’analisi transiente ai casi rappresentativi e alle configurazioni selezionate. 5. Salvare parametri e risultati in CSV oltre ai PNG.')
p('Per ogni esecuzione conservare architettura, lambda_i, mu_i, R_i, K_i, stato iniziale, motore, orizzonte, passo, soglie e revisione del codice. Il transiente attuale usa T=30, passo 0,1 e soglia greedy 0,005. Prima di interpretare scarti piccoli, confrontare casi selezionati riducendo passo e soglia e ampliando T. Sono analisi numeriche: gli intervalli di confidenza richiedono eventuali repliche di simulazione indipendenti, non la semplice ripetizione del solver.')
h('Fonti e perimetro')
base='https://github.com/LeonardoScommegna/QuantitativeEvaluationWithOris'
p('<b>Repository di riferimento:</b> <link href="'+base+'" color="#167a83">QuantitativeEvaluationWithOris</link>. Consultata nel corso della conversazione tramite copia locale della repository pubblica.','SmallCustom')
p('<b>File di riferimento:</b> <link href="'+base+'/blob/HEAD/src/main/java/it/unifi/dinfo/stlab/GSPNParameterOptimizationExperiment.java" color="#167a83">GSPNParameterOptimizationExperiment.java</link> (dimensionamento e obiettivi combinati); <link href="'+base+'/blob/HEAD/src/main/java/it/unifi/dinfo/stlab/GSPNAnalysisWithoutOrisExperiments.java" color="#167a83">GSPNAnalysisWithoutOrisExperiments.java</link> (regime, transiente e simulazione); <link href="'+base+'/blob/HEAD/ReadMe.md" color="#167a83">ReadMe.md</link> (reward e metodi).','SmallCustom')
p('<b>Codice locale esaminato:</b> src/main/java/model/Experiments.java, Constants.java, Reward.java; src/main/java/petrinet/Endpoint1_replicas.java e Endpointcondivisi.java; Main.java e output/grafici. Le osservazioni descrivono lo stato esaminato nella conversazione, incluso il pannello PNG aggiunto. Questo documento non modifica né esegue la campagna sperimentale.','SmallCustom')

def footer(canvas,doc):
    canvas.setStrokeColor(colors.HexColor('#c5d8de')); canvas.line(48,43,A4[0]-48,43)
    canvas.setFont('Helvetica',8); canvas.setFillColor(colors.HexColor('#526876'))
    canvas.drawString(48,29,'QESM | Piano degli esperimenti | 30.10.2026')
    canvas.drawRightString(A4[0]-48,29,str(doc.page))
doc=SimpleDocTemplate(str(OUT),pagesize=A4,rightMargin=48,leftMargin=48,topMargin=39,bottomMargin=57,title='Research questions e piano degli esperimenti',author='Studio QESM')
doc.build(story,onFirstPage=footer,onLaterPages=footer)
print(OUT)
