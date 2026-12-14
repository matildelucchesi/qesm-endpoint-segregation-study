package it.qesm.model;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.jfree.chart.JFreeChart;

/**
 * Layout comune dei grafici: intestazione su due righe sopra il contenuto, stessa resa nel PNG
 * e nella finestra. {@link #publish} salva il PNG in output/grafici e, se c'e' uno schermo,
 * apre la finestra.
 */
public abstract class ChartPanel extends JPanel {
    protected static final int WIDTH = 1600;
    protected static final Color GRID = new Color(220, 225, 230);
    private static final Path DIRECTORY = Path.of("output", "grafici");

    private final int height;
    private final String headline;
    private final String title;

    protected ChartPanel(int height, String headline, String title) {
        this.height = height;
        this.headline = headline;
        this.title = title;
        setPreferredSize(new Dimension(WIDTH, height));
        setBackground(Color.WHITE);
    }

    /** Disegna il contenuto sotto l'intestazione, in coordinate WIDTH x height. */
    protected abstract void drawContent(Graphics2D graphics);

    /** Se disegnare l'intestazione nell'immagine; il titolo resta comunque nella finestra. */
    protected boolean showHeader() {
        return true;
    }

    public String getTitle() {
        return headline + " - " + title;
    }

    public BufferedImage toImage() {
        var image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        render(graphics);
        graphics.dispose();
        return image;
    }

    /** Salva il PNG con nome univoco che inizia con {@code prefix} e mostra la finestra. */
    public void publish(String prefix) {
        try {
            Files.createDirectories(DIRECTORY);
            Path file = Files.createTempFile(DIRECTORY, prefix + "-", ".png");
            ImageIO.write(toImage(), "png", file.toFile());
            System.out.println("[GRAFICO] Salvato: " + file.toAbsolutePath());
        } catch (IOException exception) {
            throw new UncheckedIOException("Impossibile salvare il grafico in "
                    + DIRECTORY.toAbsolutePath(), exception);
        }
        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(() -> {
                var viewer = new JFrame(getTitle());
                viewer.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                viewer.setContentPane(this);
                viewer.pack();
                viewer.setLocationByPlatform(true);
                viewer.setVisible(true);
            });
        }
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
        if (showHeader()) {
            centered(graphics, headline, 27, 25);
            centered(graphics, title, 53, 20);
        }
        drawContent(graphics);
    }

    private static void centered(Graphics2D graphics, String text, int y, int size) {
        graphics.setFont(new Font("SansSerif", Font.BOLD, size));
        graphics.setColor(Color.BLACK);
        graphics.drawString(text, WIDTH / 2 - graphics.getFontMetrics().stringWidth(text) / 2, y);
    }

    protected static void drawChart(Graphics2D graphics, JFreeChart chart,
            double x, double y, double width, double height) {
        var child = (Graphics2D) graphics.create();
        chart.draw(child, new Rectangle2D.Double(x, y, width, height));
        child.dispose();
    }
}
