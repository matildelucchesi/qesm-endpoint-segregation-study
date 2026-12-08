package it.qesm.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.oristool.models.stpn.RewardRate;
import org.oristool.models.stpn.TransientSolution;
import org.oristool.petrinet.Marking;

/** Un unico layout per PNG e finestra, indipendente dal tipo di sweep. */
public final class TransientCharts extends JPanel {
    private static final int WIDTH = 1600;
    private static final double THROUGHPUT_TIME_LIMIT = 16;
    private static final Color GRID = new Color(220, 225, 230);
    private static final BasicStroke CURVE = new BasicStroke(1.8f);
    private static final BasicStroke REGIME = new BasicStroke(1.8f,
            BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[] {8, 6}, 0);
    private static final Color TOTAL = new Color(128, 0, 160); // viola: throughput totale
    private final List<JFreeChart> charts = new ArrayList<>();
    private final int height;
    private final List<List<String>> endpointDetails = new ArrayList<>();
    private final String title;
    private final String configurationTitle;

    /**
     * Una curva del transiente: valori campionati ogni {@code step} e valore a regime.
     * Le curve con {@code throughput} vanno nel grafico del throughput, le altre nel primo.
     */
    public record Curve(String label, String shortLabel, Color color, boolean throughput,
            double[] values, double regime) {

        /** Somma campione per campione di due curve con lo stesso passo (es. E1 + E2 segregati). */
        public Curve plus(Curve other, String label, String shortLabel, Color color) {
            int samples = Math.min(values.length, other.values.length);
            double[] sum = new double[samples];
            for (int i = 0; i < samples; i++) {
                sum[i] = values[i] + other.values[i];
            }
            return new Curve(label, shortLabel, color, throughput, sum, regime + other.regime);
        }
    }

    /** Curve e valori a regime di una soluzione transiente, una per reward. */
    public record Transient(Map<RewardKind, Curve> curves, double step, double timeLimit,
            List<String> details) {

        public Curve curve(RewardKind kind) {
            var curve = curves.get(kind);
            if (curve == null) {
                throw new IllegalArgumentException("Reward mancante nel transiente: " + kind.label());
            }
            return curve;
        }
    }

    /** Estrae le curve di tutte le reward; le repliche occupate servono solo per la tabella. */
    public static <R> Transient extract(TransientSolution<R, RewardRate> results,
            Map<RewardRate, BigDecimal> equilibrium, List<String> details) {
        int regeneration = results.getRegenerations().indexOf(results.getInitialRegeneration());
        if (regeneration < 0) {
            throw new IllegalArgumentException("Rigenerazione iniziale mancante");
        }
        Map<RewardKind, Curve> curves = new EnumMap<>(RewardKind.class);
        for (int column = 0; column < results.getColumnStates().size(); column++) {
            var reward = results.getColumnStates().get(column);
            var kind = RewardKind.of(reward);
            double reference = equilibrium.entrySet().stream()
                    .filter(entry -> entry.getKey().toString().equals(reward.toString()))
                    .mapToDouble(entry -> entry.getValue().doubleValue()).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Regime mancante per " + reward));
            double[] values = new double[results.getSamplesNumber()];
            for (int sample = 0; sample < values.length; sample++) {
                values[sample] = results.getSolution()[sample][regeneration][column];
            }
            curves.put(kind, new Curve(kind.label(), kind.shortLabel(), kind.color(),
                    kind.isThroughput(), values, reference));
        }
        return new Transient(curves, results.getStep().doubleValue(),
                results.getTimeLimit().doubleValue(), details);
    }

    /** Righe della tabella laterale per un endpoint, lette dalla marcatura della sua rete. */
    public static List<String> details(Marking marking, boolean shared, int endpoint) {
        int service = marking.getTokens("ServiceRate" + endpoint);
        int replicas = marking.getTokens("Replicas");
        int capacity = marking.getTokens("Capacity");
        return List.of("Endpoint " + endpoint,
                (shared ? "Repliche condivise: " : "Repliche: ") + replicas,
                "Capacita per replica: " + capacity,
                (shared ? "Capacita totale condivisa: " : "Capacita totale: ")
                        + (long) replicas * capacity,
                "Arrival rate: " + marking.getTokens("ArrivalRate" + endpoint),
                "Service rate: " + service + "/100 = "
                        + BigDecimal.valueOf(service, 2).stripTrailingZeros().toPlainString());
    }

    /** Grafico di una sola rete (pool condiviso o endpoint isolato). */
    public <R> TransientCharts(TransientSolution<R, RewardRate> results,
            Map<RewardRate, BigDecimal> equilibrium, Marking marking, boolean shared,
            int singleEndpoint, ExperimentType experimentType, String caseTitle) {
        this(caseTitle != null ? experimentType.title()
                        : shared ? "Endpoint segregati con risorse condivise"
                        : "Endpoint " + singleEndpoint + " isolato",
                "Transiente - " + (caseTitle != null ? caseTitle : experimentType.title()),
                single(results, equilibrium, marking, shared, singleEndpoint));
    }

    private static <R> Layout single(TransientSolution<R, RewardRate> results,
            Map<RewardRate, BigDecimal> equilibrium, Marking marking, boolean shared, int singleEndpoint) {
        var blocks = new ArrayList<List<String>>();
        for (int endpoint = shared ? 1 : singleEndpoint;
                endpoint <= (shared ? 2 : singleEndpoint); endpoint++) {
            blocks.add(details(marking, shared, endpoint));
        }
        var t = extract(results, equilibrium, List.of());
        var curves = new ArrayList<Curve>();
        for (var entry : t.curves().entrySet()) {
            if (!entry.getKey().isBusy()) {
                curves.add(entry.getValue());
            }
        }
        var x1 = t.curves().get(RewardKind.THROUGHPUT1);
        var x2 = t.curves().get(RewardKind.THROUGHPUT2);
        if (x1 != null && x2 != null) {
            // Pool condiviso: throughput complessivo dei due endpoint.
            curves.add(totalThroughput(x1, x2));
        }
        return new Layout(curves, t.timeLimit(), t.step(), blocks);
    }

    /**
     * Endpoint segregati E1 ed E2 in un unico grafico: rifiuto e repliche inattive complessivi
     * (somma delle due reti indipendenti), throughput di ciascun endpoint e totale.
     */
    public static TransientCharts segregated(Transient e1, Transient e2, ExperimentType experimentType,
            String caseTitle) {
        var curves = List.of(
                e1.curve(RewardKind.REJECTION).plus(e2.curve(RewardKind.REJECTION),
                        "Tasso di rifiuto complessivo", "rifiuto complessivo", RewardKind.REJECTION.color()),
                e1.curve(RewardKind.IDLE).plus(e2.curve(RewardKind.IDLE),
                        "Repliche inattive complessive", "inattive complessive", RewardKind.IDLE.color()),
                e1.curve(RewardKind.THROUGHPUT1),
                e2.curve(RewardKind.THROUGHPUT2),
                totalThroughput(e1.curve(RewardKind.THROUGHPUT1), e2.curve(RewardKind.THROUGHPUT2)));
        var blocks = new ArrayList<List<String>>();
        blocks.add(e1.details());
        blocks.add(e2.details());
        return new TransientCharts(experimentType.title(), "Transiente - " + caseTitle,
                new Layout(curves, Math.min(e1.timeLimit(), e2.timeLimit()), e1.step(), blocks));
    }

    private static Curve totalThroughput(Curve x1, Curve x2) {
        return x1.plus(x2, "Throughput totale", "throughput totale", TOTAL);
    }

    private record Layout(List<Curve> curves, double timeLimit, double step, List<List<String>> blocks) {
    }

    private TransientCharts(String configurationTitle, String title, Layout layout) {
        this.configurationTitle = configurationTitle;
        this.title = title;
        setBackground(Color.WHITE);
        boolean throughput = layout.curves().stream().anyMatch(Curve::throughput);
        // Negli studi di throughput le dinamiche principali stanno nei primi istanti: asse piu corto.
        double end = throughput ? Math.min(THROUGHPUT_TIME_LIMIT, layout.timeLimit()) : layout.timeLimit();
        if (throughput) {
            // Due grafici separati: unita diverse, scale diverse.
            charts.add(chart("Tasso di rifiuto e repliche inattive",
                    plot(layout, end, false, "Valore medio della reward")));
            charts.add(chart("Throughput per endpoint",
                    plot(layout, end, true, RewardKind.THROUGHPUT1.unit())));
            height = 960;
        } else {
            charts.add(chart(null, plot(layout, end, false, "Valore medio della reward")));
            height = 720;
        }
        setPreferredSize(new Dimension(WIDTH, height));
        endpointDetails.addAll(layout.blocks());
    }

    /** Curve continue e regimi tratteggiati delle reward di throughput o delle altre. */
    private static XYPlot plot(Layout layout, double end, boolean throughput, String axisLabel) {
        var data = new XYSeriesCollection();
        var references = new XYSeriesCollection();
        var renderer = new XYLineAndShapeRenderer(true, false);
        var regimeRenderer = new XYLineAndShapeRenderer(true, false);
        renderer.setDrawSeriesLineAsPath(true);
        regimeRenderer.setDrawSeriesLineAsPath(true);
        for (var curve : layout.curves()) {
            if (curve.throughput() != throughput) {
                continue;
            }
            var series = new XYSeries(curve.label());
            for (int sample = 0; sample < curve.values().length; sample++) {
                double time = layout.step() * sample;
                if (time > end + 1e-9) {
                    break;
                }
                series.add(time, curve.values()[sample]);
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
        var plot = new XYPlot(data, timeAxis(end), new NumberAxis(axisLabel), renderer);
        plot.setDataset(1, references);
        plot.setRenderer(1, regimeRenderer);
        style(plot);
        return plot;
    }

    private static NumberAxis timeAxis(double end) {
        var axis = new NumberAxis("Tempo (unita del modello)");
        axis.setRange(0, end > 0 ? end : 1);
        return axis;
    }

    private static void style(XYPlot plot) {
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(GRID);
        plot.setRangeGridlinePaint(GRID);
    }

    private static JFreeChart chart(String title, XYPlot plot) {
        var chart = new JFreeChart(title, new Font("SansSerif", Font.BOLD, 16), plot, true);
        chart.setBackgroundPaint(Color.WHITE);
        chart.setPadding(new RectangleInsets(0, 0, 0, 14)); // spazio per l ultima etichetta del tempo
        return chart;
    }

    public String getTitle() {
        return configurationTitle + " - " + title;
    }

    public BufferedImage toImage() {
        var image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        render(graphics);
        graphics.dispose();
        return image;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        var scaled = (Graphics2D) graphics.create();
        double scale = Math.min(getWidth() / (double) WIDTH, getHeight() / (double) height);
        scaled.translate((getWidth() - WIDTH * scale) / 2, (getHeight() - height * scale) / 2);
        scaled.scale(scale, scale);
        render(scaled);
        scaled.dispose();
    }

    private void render(Graphics2D graphics) {
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, WIDTH, height);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        centered(graphics, configurationTitle, 27, WIDTH / 2, 25);
        centered(graphics, title, 53, WIDTH / 2, 20);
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

    private static void centered(Graphics2D graphics, String text, int y, int center, int size) {
        graphics.setFont(new Font("SansSerif", Font.BOLD, size));
        graphics.setColor(Color.BLACK);
        graphics.drawString(text, center - graphics.getFontMetrics().stringWidth(text) / 2, y);
    }

    private static void drawChart(Graphics2D graphics, JFreeChart chart,
            double x, double y, double width, double height) {
        var child = (Graphics2D) graphics.create();
        chart.draw(child, new Rectangle2D.Double(x, y, width, height));
        child.dispose();
    }
}
