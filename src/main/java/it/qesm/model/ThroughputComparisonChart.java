package it.qesm.model;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Locale;

import javax.swing.JPanel;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.StackedBarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 * Confronto a regime fra gli scenari di uno studio di throughput: a sinistra le richieste
 * offerte divise in servite e rifiutate per endpoint, a destra come si dividono le repliche.
 */
public final class ThroughputComparisonChart extends JPanel {
    private static final int WIDTH = 1600;
    private static final int HEIGHT = 740;
    private static final Color GRID = new Color(220, 225, 230);
    private static final Color IDLE = new Color(205, 210, 216);
    private final JFreeChart requests;
    private final JFreeChart replicas;
    private final List<ThroughputResult> results;
    private final String title;
    private final String headline;

    public ThroughputComparisonChart(List<ThroughputResult> results, ExperimentType type) {
        this(results, type, null);
    }

    /**
     * @param caseTitle scenario a cui si riferiscono tutte le barre (confronto con la
     *                  segregazione); null quando le barre sono scenari diversi.
     */
    public ThroughputComparisonChart(List<ThroughputResult> results, ExperimentType type, String caseTitle) {
        if (results.isEmpty()) {
            throw new IllegalArgumentException("Nessuno scenario da confrontare");
        }
        this.results = List.copyOf(results);
        // Intestazione: l'esperimento. Sottotitolo: lo scenario, oppure il confronto fra scenari.
        this.headline = type.title();
        this.title = caseTitle != null
                ? "Confronto a regime - " + caseTitle
                : "Confronto a regime fra gli scenari";
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.WHITE);

        Color e1 = RewardKind.THROUGHPUT1.color();
        Color e2 = RewardKind.THROUGHPUT2.color();
        var offered = new DefaultCategoryDataset();
        var occupancy = new DefaultCategoryDataset();
        for (var result : this.results) {
            String category = category(result);
            offered.addValue(result.x1(), "Servite E1", category);
            offered.addValue(result.x2(), "Servite E2", category);
            offered.addValue(result.rejected1(), "Rifiutate E1", category);
            offered.addValue(result.rejected2(), "Rifiutate E2", category);
            occupancy.addValue(result.busy1(), "Occupate da E1", category);
            occupancy.addValue(result.busy2(), "Occupate da E2", category);
            occupancy.addValue(result.idle(), "Inattive", category);
        }
        requests = chart("Richieste offerte: servite e rifiutate", offered,
                new NumberAxis("Richieste / unita di tempo"), e1, e2, tint(e1), tint(e2));
        var replicaAxis = new NumberAxis("Repliche (in media)");
        int replicaCount = this.results.get(0).replicas();
        replicaAxis.setRange(0, replicaCount);
        replicaAxis.setTickUnit(new NumberTickUnit(1));
        replicas = chart("Ripartizione delle " + replicaCount + " repliche", occupancy,
                replicaAxis, e1, e2, IDLE);
    }

    private static String category(ThroughputResult result) {
        return String.format(Locale.ROOT, "%s (rho %.2f)", result.scenario().name(), result.rho());
    }

    /** Le rifiutate usano una tinta chiara dello stesso colore: stesso endpoint, richieste perse. */
    private static Color tint(Color color) {
        return new Color((color.getRed() + 2 * 255) / 3, (color.getGreen() + 2 * 255) / 3,
                (color.getBlue() + 2 * 255) / 3);
    }

    private static JFreeChart chart(String name, CategoryDataset data, NumberAxis axis, Color... colors) {
        var renderer = new StackedBarRenderer();
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setDrawBarOutline(false);
        for (int series = 0; series < colors.length; series++) {
            renderer.setSeriesPaint(series, colors[series]);
        }
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}",
                new DecimalFormat("0.00")) {
            @Override
            public String generateLabel(CategoryDataset dataset, int row, int column) {
                Number value = dataset.getValue(row, column);
                // I segmenti troppo stretti restano senza etichetta.
                return value == null || value.doubleValue() < 0.08 ? null
                        : super.generateLabel(dataset, row, column);
            }
        });
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new Font("SansSerif", Font.BOLD, 13));
        renderer.setDefaultItemLabelPaint(Color.BLACK);
        for (int series = 0; series < colors.length; series++) {
            var c = colors[series];
            // Etichette bianche sui colori scuri, nere sugli altri.
            if (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue() < 140) {
                renderer.setSeriesItemLabelPaint(series, Color.WHITE);
            }
        }
        var categories = new CategoryAxis(null);
        categories.setTickLabelFont(new Font("SansSerif", Font.BOLD, 14));
        categories.setCategoryMargin(0.35);
        var plot = new CategoryPlot(data, categories, axis, renderer);
        plot.setOrientation(PlotOrientation.HORIZONTAL);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeGridlinePaint(GRID);
        var chart = new JFreeChart(name, new Font("SansSerif", Font.BOLD, 16), plot, true);
        chart.setBackgroundPaint(Color.WHITE);
        return chart;
    }

    public String getTitle() {
        return headline + " - " + title;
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
        centered(graphics, headline, 27, WIDTH / 2, 25);
        centered(graphics, title, 53, WIDTH / 2, 20);
        drawChart(graphics, requests, 20, 75, 960, 640);
        drawChart(graphics, replicas, 1000, 75, 580, 640);
    }

    /** La tabella dei valori a regime va in console: nel PNG resta solo il grafico. */
    public void printTable() {
        // Le console di Windows (code page 850/1252) non hanno le lettere greche: in console
        // vanno scritte per esteso, nel grafico restano simboli.
        System.out.println("[THROUGHPUT] " + getTitle().replace("ρ", "rho").replace("λ", "lambda"));
        System.out.printf("%-14s %9s %9s %10s %8s %8s %8s %8s %12s%n", "Scenario", "l1/l2", "SR1/SR2",
                "P rifiuto", "X1", "X2", "X tot", "Inattive", "Occ. E1/E2");
        for (var result : results) {
            var scenario = result.scenario();
            System.out.printf(Locale.ROOT, "%-14s %9s %9s %10.4f %8.3f %8.3f %8.3f %8.2f %12s%n",
                    scenario.name(),
                    scenario.arrivalRate1() + "/" + scenario.arrivalRate2(),
                    scenario.serviceRate1() + "/" + scenario.serviceRate2(),
                    result.rejectionProbability(), result.x1(), result.x2(),
                    result.x1() + result.x2(), result.idle(),
                    String.format(Locale.ROOT, "%.2f/%.2f", result.busy1(), result.busy2()));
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
