package it.qesm.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.oristool.petrinet.Marking;

/**
 * Transiente di una configurazione: curve continue e regimi tratteggiati. Negli studi di
 * throughput i pannelli sono tre (rifiuto, repliche occupate, throughput), a tutta larghezza,
 * con scale fissate da chi crea il grafico e i parametri degli endpoint in una riga sotto il
 * titolo; negli altri studi c'e' un solo pannello, con i parametri in una colonna a destra.
 */
public final class TransientCharts extends ChartPanel {
    // Fino a 30 le curve dei casi piu' lenti (pool condiviso sotto carico) arrivano al regime.
    private static final double THROUGHPUT_TIME_LIMIT = 30;
    private static final int TOP = 65;
    private static final int PANEL_HEIGHT = 435;
    private static final int PANEL_SPACING = 450;
    // Negli studi di throughput la riga dei parametri sposta in basso i pannelli.
    private static final int PARAMETER_LINE = 25;
    private static final int FULL_WIDTH = 1555;
    private static final BasicStroke CURVE = new BasicStroke(1.8f);
    private static final BasicStroke REGIME = new BasicStroke(1.8f,
            BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[] {8, 6}, 0);

    /** Un pannello: titolo, curve e asse verticale; {@code upper} NaN lascia la scala automatica. */
    private record Panel(String title, String axisLabel, List<Curve> curves, double upper) {
    }

    private final List<JFreeChart> charts = new ArrayList<>();
    private final List<List<String>> endpointDetails;
    private final String parameterLine;

    /** Studi su repliche, capacita' e tassi: un pannello con rifiuto e repliche inattive. */
    public TransientCharts(Analysis analysis, ExperimentType experimentType) {
        this(configuration(analysis.endpoint()), "Transiente - " + experimentType.title(),
                List.of(new Panel(null, "Valore medio della reward", baseCurves(analysis), Double.NaN)),
                analysis.step(), analysis.timeLimit(), details(analysis), null);
    }

    /**
     * Pool condiviso negli studi di throughput.
     * @param rejectionUpper limite dell'asse del rifiuto, uguale per i grafici da confrontare
     * @param throughputUpper limite dell'asse del throughput
     */
    public static TransientCharts shared(Analysis analysis, ExperimentType experimentType, String caseTitle,
            double rejectionUpper, double throughputUpper) {
        return throughput(experimentType.title(), caseTitle, ThroughputCurves.shared(analysis),
                analysis.marking().getTokens("Replicas"), rejectionUpper, throughputUpper,
                analysis, sharedLine(analysis));
    }

    /** Endpoint segregati E1 ed E2 della stessa divisione, con le stesse scale del condiviso. */
    public static TransientCharts segregated(Analysis e1, Analysis e2, String caseTitle,
            double rejectionUpper, double throughputUpper) {
        int replicas = e1.marking().getTokens("Replicas") + e2.marking().getTokens("Replicas");
        return throughput(ExperimentType.SEGREGATED_SCENARIOS.title(), caseTitle,
                ThroughputCurves.segregated(e1, e2), replicas, rejectionUpper, throughputUpper, e1,
                endpointLine(e1) + SEPARATOR + endpointLine(e2));
    }

    private static TransientCharts throughput(String headline, String caseTitle, ThroughputCurves curves,
            int replicas, double rejectionUpper, double throughputUpper, Analysis timing,
            String parameterLine) {
        var panels = List.of(
                new Panel("Tasso di rifiuto", "Richieste rifiutate / unita di tempo",
                        curves.rejection(), rejectionUpper),
                // Asse fisso da 0 al numero di repliche: stesso riferimento in ogni assetto.
                new Panel("Repliche occupate", "Repliche (in media)", curves.busy(), replicas),
                new Panel("Throughput per endpoint", RewardKind.THROUGHPUT_UNIT,
                        curves.throughput(), throughputUpper));
        // Orizzonte degli studi di throughput, al massimo quello calcolato dall'analisi.
        return new TransientCharts(headline, "Transiente - " + caseTitle, panels, timing.step(),
                Math.min(THROUGHPUT_TIME_LIMIT, timing.timeLimit()), List.of(), parameterLine);
    }

    private TransientCharts(String headline, String title, List<Panel> panels, double step, double end,
            List<List<String>> endpointDetails, String parameterLine) {
        super(panels.size() == 1 ? 720 : TOP + PARAMETER_LINE + PANEL_SPACING * panels.size() + 5,
                headline, title);
        this.endpointDetails = endpointDetails;
        this.parameterLine = parameterLine;
        for (var panel : panels) {
            charts.add(chart(panel.title(), plot(panel, step, end)));
        }
    }

    private static String configuration(EndpointType endpoint) {
        return switch (endpoint) {
            case SHARED_ENDPOINTS -> "Endpoint segregati con risorse condivise";
            case ENDPOINT1 -> "Endpoint 1 isolato";
            case ENDPOINT2 -> "Endpoint 2 isolato";
        };
    }

    /** Rifiuto e repliche inattive: le reward degli studi che non riguardano il throughput. */
    private static List<Curve> baseCurves(Analysis analysis) {
        var curves = new ArrayList<Curve>();
        analysis.curves().forEach((kind, curve) -> {
            if (kind == RewardKind.REJECTION || kind == RewardKind.IDLE) {
                curves.add(curve);
            }
        });
        return curves;
    }

    private static final String SEPARATOR = "    \u00b7    ";

    /** Riga dei parametri del pool condiviso: repliche del pool e tassi dei due endpoint. */
    private static String sharedLine(Analysis analysis) {
        var line = new StringBuilder("Pool: " + analysis.marking().getTokens("Replicas") + " repliche condivise");
        for (int endpoint : analysis.endpoint().numbers()) {
            line.append(SEPARATOR).append(rates(analysis.marking(), endpoint, "E" + endpoint + ": "));
        }
        return line.toString();
    }

    /** Parametri di un endpoint isolato: repliche e tassi, per esempio "E1: 1 replica, λ1 = 3, μ1 = 0.25". */
    private static String endpointLine(Analysis analysis) {
        int endpoint = analysis.endpoint().numbers().get(0);
        int replicas = analysis.marking().getTokens("Replicas");
        String prefix = "E" + endpoint + ": " + replicas + (replicas == 1 ? " replica, " : " repliche, ");
        return rates(analysis.marking(), endpoint, prefix);
    }

    /** Tasso di arrivo e tasso di servizio effettivo (ServiceRate/100) di un endpoint. */
    private static String rates(Marking marking, int endpoint, String prefix) {
        String mu = BigDecimal.valueOf(marking.getTokens("ServiceRate" + endpoint), 2)
                .stripTrailingZeros().toPlainString();
        return prefix + "\u03bb" + endpoint + " = " + marking.getTokens("ArrivalRate" + endpoint)
                + ", \u03bc" + endpoint + " = " + mu;
    }

    /** Parametri degli endpoint della rete, letti dalla marcatura iniziale. */
    private static List<List<String>> details(Analysis analysis) {
        Marking marking = analysis.marking();
        boolean shared = analysis.endpoint() == EndpointType.SHARED_ENDPOINTS;
        var blocks = new ArrayList<List<String>>();
        for (int endpoint : analysis.endpoint().numbers()) {
            int service = marking.getTokens("ServiceRate" + endpoint);
            int replicas = marking.getTokens("Replicas");
            int capacity = marking.getTokens("Capacity");
            blocks.add(List.of("Endpoint " + endpoint,
                    (shared ? "Repliche condivise: " : "Repliche: ") + replicas,
                    "Capacita per replica: " + capacity,
                    (shared ? "Capacita totale condivisa: " : "Capacita totale: ")
                            + (long) replicas * capacity,
                    "Arrival rate: " + marking.getTokens("ArrivalRate" + endpoint),
                    "Service rate: " + service + "/100 = "
                            + BigDecimal.valueOf(service, 2).stripTrailingZeros().toPlainString()));
        }
        return blocks;
    }

    /** Curve continue e regimi tratteggiati del pannello. */
    private static XYPlot plot(Panel panel, double step, double end) {
        var data = new XYSeriesCollection();
        var references = new XYSeriesCollection();
        var renderer = new XYLineAndShapeRenderer(true, false);
        var regimeRenderer = new XYLineAndShapeRenderer(true, false);
        renderer.setDrawSeriesLineAsPath(true);
        regimeRenderer.setDrawSeriesLineAsPath(true);
        for (var curve : panel.curves()) {
            var series = new XYSeries(curve.label());
            for (int sample = 0; sample < curve.values().length && step * sample <= end + 1e-9; sample++) {
                series.add(step * sample, curve.values()[sample]);
            }
            var baseline = new XYSeries("Regime: " + curve.shortLabel());
            baseline.add(0, curve.regime());
            baseline.add(end, curve.regime());
            int index = data.getSeriesCount();
            data.addSeries(series);
            references.addSeries(baseline);
            renderer.setSeriesPaint(index, curve.color());
            renderer.setSeriesStroke(index, CURVE);
            regimeRenderer.setSeriesPaint(index, curve.color());
            regimeRenderer.setSeriesStroke(index, REGIME);
        }
        var time = new NumberAxis("Tempo (unita del modello)");
        time.setRange(0, end > 0 ? end : 1);
        var values = new NumberAxis(panel.axisLabel());
        if (!Double.isNaN(panel.upper())) {
            values.setRange(0, panel.upper());
        }
        var plot = new XYPlot(data, time, values, renderer);
        plot.setDataset(1, references);
        plot.setRenderer(1, regimeRenderer);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(GRID);
        plot.setRangeGridlinePaint(GRID);
        return plot;
    }

    private static JFreeChart chart(String title, XYPlot plot) {
        var chart = new JFreeChart(title, new Font("SansSerif", Font.BOLD, 16), plot, true);
        chart.setBackgroundPaint(Color.WHITE);
        chart.setPadding(new RectangleInsets(0, 0, 0, 14)); // spazio per l ultima etichetta del tempo
        return chart;
    }

    @Override
    protected void drawContent(Graphics2D graphics) {
        if (charts.size() == 1) {
            drawChart(graphics, charts.get(0), 20, TOP, 1250, 625);
        } else {
            for (int i = 0; i < charts.size(); i++) {
                drawChart(graphics, charts.get(i), 20, TOP + PARAMETER_LINE + PANEL_SPACING * i,
                        FULL_WIDTH, PANEL_HEIGHT);
            }
        }
        if (parameterLine != null) {
            graphics.setColor(Color.BLACK);
            graphics.setFont(new Font("SansSerif", Font.PLAIN, 17));
            int width = graphics.getFontMetrics().stringWidth(parameterLine);
            graphics.drawString(parameterLine, WIDTH / 2 - width / 2, 80);
        }
        int y = 155;
        graphics.setColor(Color.BLACK);
        for (var block : endpointDetails) {
            for (int line = 0; line < block.size(); line++) {
                graphics.setFont(new Font("SansSerif", line == 0 ? Font.BOLD : Font.PLAIN,
                        line == 0 ? 19 : 16));
                graphics.drawString(block.get(line), 1310, y);
                y += 30;
            }
            y += 30;
        }
    }
}
