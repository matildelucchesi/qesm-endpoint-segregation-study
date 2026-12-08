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
 * Transiente di una rete (o di due endpoint segregati sommati): curve continue, regimi
 * tratteggiati e a destra i parametri degli endpoint. Con il throughput i grafici sono due.
 */
public final class TransientCharts extends ChartPanel {
    private static final double THROUGHPUT_TIME_LIMIT = 16;
    private static final BasicStroke CURVE = new BasicStroke(1.8f);
    private static final BasicStroke REGIME = new BasicStroke(1.8f,
            BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[] {8, 6}, 0);
    private static final Color TOTAL = new Color(128, 0, 160); // viola: throughput totale
    private final List<JFreeChart> charts = new ArrayList<>();
    private final List<List<String>> endpointDetails;

    /**
     * Grafico di una sola rete (pool condiviso o endpoint isolato).
     * @param caseTitle scenario degli studi di throughput; null negli altri studi.
     */
    public TransientCharts(Analysis analysis, ExperimentType experimentType, String caseTitle) {
        this(caseTitle != null ? experimentType.title() : configuration(analysis.endpoint()),
                "Transiente - " + (caseTitle != null ? caseTitle : experimentType.title()),
                curvesOf(analysis), analysis, details(analysis));
    }

    /**
     * Endpoint segregati E1 ed E2 in un unico grafico: rifiuto e repliche inattive complessivi
     * (somma delle due reti indipendenti), throughput di ciascun endpoint e totale.
     */
    public static TransientCharts segregated(Analysis e1, Analysis e2, String caseTitle) {
        var curves = List.of(
                e1.curve(RewardKind.REJECTION).plus(e2.curve(RewardKind.REJECTION),
                        "Tasso di rifiuto complessivo", "rifiuto complessivo", RewardKind.REJECTION.color()),
                e1.curve(RewardKind.IDLE).plus(e2.curve(RewardKind.IDLE),
                        "Repliche inattive complessive", "inattive complessive", RewardKind.IDLE.color()),
                e1.curve(RewardKind.THROUGHPUT1),
                e2.curve(RewardKind.THROUGHPUT2),
                total(e1.curve(RewardKind.THROUGHPUT1), e2.curve(RewardKind.THROUGHPUT2)));
        var details = new ArrayList<List<String>>(details(e1));
        details.addAll(details(e2));
        return new TransientCharts(ExperimentType.SEGREGATED_SCENARIOS.title(), "Transiente - " + caseTitle,
                curves, e1, details);
    }

    private TransientCharts(String headline, String title, List<Curve> curves, Analysis timing,
            List<List<String>> endpointDetails) {
        super(curves.stream().anyMatch(Curve::throughput) ? 960 : 720, headline, title);
        this.endpointDetails = endpointDetails;
        boolean throughput = curves.stream().anyMatch(Curve::throughput);
        // Negli studi di throughput le dinamiche principali stanno nei primi istanti: asse piu corto.
        double end = throughput ? Math.min(THROUGHPUT_TIME_LIMIT, timing.timeLimit()) : timing.timeLimit();
        if (throughput) {
            // Due grafici separati: unita diverse, scale diverse.
            charts.add(chart("Tasso di rifiuto e repliche inattive",
                    plot(curves, timing.step(), end, false, "Valore medio della reward")));
            charts.add(chart("Throughput per endpoint",
                    plot(curves, timing.step(), end, true, RewardKind.THROUGHPUT_UNIT)));
        } else {
            charts.add(chart(null, plot(curves, timing.step(), end, false, "Valore medio della reward")));
        }
    }

    private static String configuration(EndpointType endpoint) {
        return switch (endpoint) {
            case SHARED_ENDPOINTS -> "Endpoint segregati con risorse condivise";
            case ENDPOINT1 -> "Endpoint 1 isolato";
            case ENDPOINT2 -> "Endpoint 2 isolato";
        };
    }

    /** Le repliche occupate non si disegnano; con due throughput si aggiunge il totale. */
    private static List<Curve> curvesOf(Analysis analysis) {
        var curves = new ArrayList<Curve>();
        analysis.curves().forEach((kind, curve) -> {
            if (!kind.isBusy()) {
                curves.add(curve);
            }
        });
        var x1 = analysis.curves().get(RewardKind.THROUGHPUT1);
        var x2 = analysis.curves().get(RewardKind.THROUGHPUT2);
        if (x1 != null && x2 != null) {
            curves.add(total(x1, x2));
        }
        return curves;
    }

    private static Curve total(Curve x1, Curve x2) {
        return x1.plus(x2, "Throughput totale", "throughput totale", TOTAL);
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

    /** Curve continue e regimi tratteggiati delle reward di throughput o delle altre. */
    private static XYPlot plot(List<Curve> curves, double step, double end, boolean throughput,
            String axisLabel) {
        var data = new XYSeriesCollection();
        var references = new XYSeriesCollection();
        var renderer = new XYLineAndShapeRenderer(true, false);
        var regimeRenderer = new XYLineAndShapeRenderer(true, false);
        renderer.setDrawSeriesLineAsPath(true);
        regimeRenderer.setDrawSeriesLineAsPath(true);
        for (var curve : curves) {
            if (curve.throughput() != throughput) {
                continue;
            }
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
        var plot = new XYPlot(data, time, new NumberAxis(axisLabel), renderer);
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
            drawChart(graphics, charts.get(0), 20, 65, 1250, 625);
        } else {
            drawChart(graphics, charts.get(0), 20, 65, 1250, 435);
            drawChart(graphics, charts.get(1), 20, 515, 1250, 435);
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
