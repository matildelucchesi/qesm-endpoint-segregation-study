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
    private final List<JFreeChart> charts = new ArrayList<>();
    private final int height;
    private final List<List<String>> endpointDetails = new ArrayList<>();
    private final String title;
    private final String configurationTitle;

    public <R> TransientCharts(TransientSolution<R, RewardRate> results,
            Map<RewardRate, BigDecimal> equilibrium, Marking marking, boolean shared,
            int singleEndpoint, ExperimentType experimentType, String caseTitle) {
        // Negli studi di throughput il titolo indica lo scenario, non l'intero studio.
        title = "Transiente - " + (caseTitle != null ? caseTitle : experimentType.title());
        configurationTitle = shared ? "Endpoint segregati con risorse condivise"
                : "Endpoint " + singleEndpoint + " isolato";
        setBackground(Color.WHITE);
        int regeneration = results.getRegenerations().indexOf(results.getInitialRegeneration());
        if (regeneration < 0) {
            throw new IllegalArgumentException("Rigenerazione iniziale mancante");
        }
        var columns = results.getColumnStates();
        boolean throughput = columns.stream().anyMatch(reward -> RewardKind.of(reward).isThroughput());
        // Negli studi di throughput le dinamiche principali stanno nei primi istanti: asse piu corto.
        double end = throughput
                ? Math.min(THROUGHPUT_TIME_LIMIT, results.getTimeLimit().doubleValue())
                : results.getTimeLimit().doubleValue();
        if (throughput) {
            // Due grafici separati: unita diverse, scale diverse.
            charts.add(chart("Tasso di rifiuto e repliche inattive", plot(results, equilibrium,
                    regeneration, end, false, "Valore medio della reward")));
            charts.add(chart("Throughput per endpoint", plot(results, equilibrium,
                    regeneration, end, true, RewardKind.THROUGHPUT1.unit())));
            height = 960;
        } else {
            charts.add(chart(null, plot(results, equilibrium, regeneration, end, false,
                    "Valore medio della reward")));
            height = 720;
        }
        setPreferredSize(new Dimension(WIDTH, height));
        for (int endpoint = shared ? 1 : singleEndpoint;
                endpoint <= (shared ? 2 : singleEndpoint); endpoint++) {
            int service = marking.getTokens("ServiceRate" + endpoint);
            int replicas = marking.getTokens("Replicas");
            int capacity = marking.getTokens("Capacity");
            endpointDetails.add(List.of("Endpoint " + endpoint,
                    (shared ? "Repliche condivise: " : "Repliche: ") + replicas,
                    "Capacita per replica: " + capacity,
                    (shared ? "Capacita totale condivisa: " : "Capacita totale: ")
                            + (long) replicas * capacity,
                    "Arrival rate: " + marking.getTokens("ArrivalRate" + endpoint),
                    "Service rate: " + service + "/100 = "
                            + BigDecimal.valueOf(service, 2).stripTrailingZeros().toPlainString()));
        }
    }

    /** Curve continue e regimi tratteggiati delle reward di throughput o delle altre. */
    private static <R> XYPlot plot(TransientSolution<R, RewardRate> results,
            Map<RewardRate, BigDecimal> equilibrium, int regeneration, double end,
            boolean throughput, String axisLabel) {
        var data = new XYSeriesCollection();
        var references = new XYSeriesCollection();
        var renderer = new XYLineAndShapeRenderer(true, false);
        var regimeRenderer = new XYLineAndShapeRenderer(true, false);
        renderer.setDrawSeriesLineAsPath(true);
        regimeRenderer.setDrawSeriesLineAsPath(true);
        for (int column = 0; column < results.getColumnStates().size(); column++) {
            var reward = results.getColumnStates().get(column);
            var kind = RewardKind.of(reward);
            if (kind.isThroughput() != throughput) {
                continue;
            }
            double reference = equilibrium.entrySet().stream()
                    .filter(entry -> entry.getKey().toString().equals(reward.toString()))
                    .mapToDouble(entry -> entry.getValue().doubleValue()).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Regime mancante per " + reward));
            var series = new XYSeries(kind.label());
            for (int sample = 0; sample < results.getSamplesNumber(); sample++) {
                double time = results.getStep().multiply(BigDecimal.valueOf(sample)).doubleValue();
                if (time > end + 1e-9) {
                    break;
                }
                series.add(time, results.getSolution()[sample][regeneration][column]);
            }
            var baseline = new XYSeries("Regime: " + kind.shortLabel());
            baseline.add(0, reference);
            baseline.add(end, reference);
            int index = data.getSeriesCount();
            data.addSeries(series);
            references.addSeries(baseline);
            renderer.setSeriesPaint(index, kind.color());
            renderer.setSeriesStroke(index, CURVE);
            regimeRenderer.setSeriesPaint(index, kind.color());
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
