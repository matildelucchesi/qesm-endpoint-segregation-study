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
import org.jfree.chart.renderer.xy.XYDifferenceRenderer;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.oristool.models.stpn.RewardRate;
import org.oristool.models.stpn.TransientSolution;
import org.oristool.petrinet.Marking;

/** Un unico layout per PNG e finestra, indipendente dal tipo di sweep. */
public final class TransientCharts extends JPanel {
    private static final int WIDTH = 1600;
    private static final int HEIGHT = 1120;
    private static final Color GRID = new Color(220, 225, 230);
    private static final BasicStroke CURVE = new BasicStroke(1.8f);
    private static final BasicStroke REGIME = new BasicStroke(1.8f,
            BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[] {8, 6}, 0);
    private final JFreeChart mainChart;
    private final List<JFreeChart> details = new ArrayList<>();
    private final List<List<String>> endpointDetails = new ArrayList<>();
    private final String title;
    private final String configurationTitle;

    public <R> TransientCharts(TransientSolution<R, RewardRate> results,
            Map<RewardRate, BigDecimal> equilibrium, Marking marking, boolean shared,
            int singleEndpoint, ExperimentType experimentType) {
        title = "Transiente - " + experimentType.title();
        configurationTitle = shared ? "Endpoint segregati con risorse condivise"
                : "Endpoint " + singleEndpoint + " isolato";
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.WHITE);
        var data = new XYSeriesCollection();
        var references = new XYSeriesCollection();
        var renderer = new XYLineAndShapeRenderer(true, false);
        var regimeRenderer = new XYLineAndShapeRenderer(true, false);
        renderer.setDrawSeriesLineAsPath(true);
        regimeRenderer.setDrawSeriesLineAsPath(true);
        int regeneration = results.getRegenerations().indexOf(results.getInitialRegeneration());
        if (regeneration < 0) {
            throw new IllegalArgumentException("Rigenerazione iniziale mancante");
        }
        double end = results.getTimeLimit().doubleValue();
        for (int column = 0; column < results.getColumnStates().size(); column++) {
            var reward = results.getColumnStates().get(column);
            boolean rejection = reward.toString().contains("Pool==0");
            String name = rejection ? "Tasso di rifiuto" : "Repliche inattive";
            Color color = rejection ? Color.RED : Color.BLUE;
            double reference = equilibrium.entrySet().stream()
                    .filter(entry -> entry.getKey().toString().equals(reward.toString()))
                    .mapToDouble(entry -> entry.getValue().doubleValue()).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Regime mancante per " + reward));
            var series = new XYSeries(name);
            for (int sample = 0; sample < results.getSamplesNumber(); sample++) {
                series.add(results.getStep().multiply(BigDecimal.valueOf(sample)).doubleValue(),
                        results.getSolution()[sample][regeneration][column]);
            }
            var baseline = new XYSeries(rejection ? "Regime: rifiuto" : "Regime: inattive");
            baseline.add(0, reference);
            baseline.add(end, reference);
            data.addSeries(series);
            references.addSeries(baseline);
            renderer.setSeriesPaint(column, color);
            renderer.setSeriesStroke(column, CURVE);
            regimeRenderer.setSeriesPaint(column, color);
            regimeRenderer.setSeriesStroke(column, REGIME);

            // La fascia evidenzia la distanza anche quando la curva attraversa il regime.
            var pair = new XYSeriesCollection();
            pair.addSeries(series);
            pair.addSeries(baseline);
            var fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 45);
            var difference = new XYDifferenceRenderer(fill, fill, false);
            difference.setSeriesPaint(0, color);
            difference.setSeriesPaint(1, color);
            difference.setSeriesStroke(0, CURVE);
            difference.setSeriesStroke(1, REGIME);
            var detail = new XYPlot(pair, timeAxis(end), new NumberAxis(rejection
                    ? "Richieste / unita di tempo" : "Numero medio di repliche"), difference);
            style(detail);
            details.add(chart(name, detail));
        }
        var main = new XYPlot(data, timeAxis(end),
                new NumberAxis("Valore medio della reward"), renderer);
        main.setDataset(1, references);
        main.setRenderer(1, regimeRenderer);
        style(main);
        mainChart = chart(null, main);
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
        return chart;
    }

    public String getTitle() {
        return configurationTitle + " - " + title;
    }

    public BufferedImage toImage() {
        var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        render(graphics);
        graphics.dispose();
        return image;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        var scaled = (Graphics2D) graphics.create();
        double scale = Math.min(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        scaled.translate((getWidth() - WIDTH * scale) / 2, (getHeight() - HEIGHT * scale) / 2);
        scaled.scale(scale, scale);
        render(scaled);
        scaled.dispose();
    }

    private void render(Graphics2D graphics) {
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        centered(graphics, configurationTitle, 27, WIDTH / 2, 25);
        centered(graphics, title, 53, WIDTH / 2, 20);
        drawChart(graphics, mainChart, 20, 65, 1250, 625);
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
        centered(graphics, "Distanza dal regime: area tra curva e riferimento", 735, 645, 20);
        double width = 1250.0 / Math.max(1, details.size());
        for (int i = 0; i < details.size(); i++) {
            drawChart(graphics, details.get(i), 20 + i * width, 755, width - 5, 305);
        }
        graphics.setFont(new Font("SansSerif", Font.PLAIN, 14));
        graphics.setColor(Color.DARK_GRAY);
        String note = "Curve continue | Regimi tratteggiati | Spessore verticale della fascia = scarto assoluto";
        graphics.drawString(note, 645 - graphics.getFontMetrics().stringWidth(note) / 2, 1085);
        graphics.drawString("Tassi per unita di tempo del modello", 1310, 565);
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
