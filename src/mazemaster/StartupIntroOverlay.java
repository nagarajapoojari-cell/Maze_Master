package mazemaster;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * PlayStation-inspired 60 FPS animated startup intro overlay with a Skip button
 * and keyboard shortcut (Space / Enter / Esc).
 */
public class StartupIntroOverlay extends JPanel {

    private static final double TOTAL_DURATION_SEC = 7.0;
    private static final Color BG_VOID = new Color(0x05, 0x07, 0x0B);
    private static final Color LIME = new Color(0xA7, 0xC9, 0x57);
    private static final Color CYAN = new Color(0x52, 0xC4, 0xF0);
    private static final Color GOLD = new Color(0xE2, 0xB8, 0x42);
    private static final Color IVORY = new Color(0xF5, 0xF3, 0xEC);

    private final Runnable onFinished;
    private final Timer animTimer;
    private long startNanos;
    private double elapsedSec;
    private final Rectangle2D.Double skipBounds = new Rectangle2D.Double();
    private boolean skipHovered;

    public StartupIntroOverlay(Runnable onFinished) {
        this.onFinished = onFinished;
        setOpaque(false);
        setFocusable(true);

        this.animTimer = new Timer(16, e -> {
            elapsedSec = (System.nanoTime() - startNanos) / 1_000_000_000.0;
            if (elapsedSec >= TOTAL_DURATION_SEC) {
                finishIntro();
            } else {
                repaint();
            }
        });
        this.animTimer.setInitialDelay(0);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (skipBounds.contains(e.getPoint())) {
                    finishIntro();
                }
            }
        });

        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean hover = skipBounds.contains(e.getPoint());
                if (hover != skipHovered) {
                    skipHovered = hover;
                    setCursor(hover ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                    repaint();
                }
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER || code == KeyEvent.VK_ESCAPE) {
                    finishIntro();
                }
            }
        });
    }

    public void start() {
        this.startNanos = System.nanoTime();
        this.elapsedSec = 0.0;
        setVisible(true);
        requestFocusInWindow();
        animTimer.start();
    }

    public void stopAndHide() {
        animTimer.stop();
        setVisible(false);
    }

    private void finishIntro() {
        animTimer.stop();
        setVisible(false);
        if (onFinished != null) {
            onFinished.run();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        double cx = w / 2.0;
        double cy = h / 2.0 - 24.0;

        // Global fade-out in final 0.8s
        float globalAlpha = elapsedSec > 6.2
            ? (float) Math.max(0.0, 1.0 - (elapsedSec - 6.2) / 0.8)
            : 1.0f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, globalAlpha));

        // 1. Deep Obsidian Background + Central Light Bloom
        g2.setColor(BG_VOID);
        g2.fillRect(0, 0, w, h);

        double bloomProgress = Math.min(1.0, elapsedSec / 1.0);
        float bloomR = (float) Math.max(80.0, Math.min(w, h) * (0.25 + 0.35 * bloomProgress));
        g2.setPaint(new RadialGradientPaint(
            new Point2D.Double(cx, cy),
            bloomR,
            new float[] {0.0f, 0.45f, 1.0f},
            new Color[] {
                new Color(0x1D, 0x3D, 0x5A, (int) (160 * bloomProgress)),
                new Color(0x12, 0x20, 0x2E, (int) (90 * bloomProgress)),
                new Color(0x05, 0x07, 0x0B, 0)
            }
        ));
        g2.fillRect(0, 0, w, h);

        // 2. Kinetic Labyrinth Rings (PlayStation geometric feel)
        double ringExpand = Math.min(1.0, elapsedSec / 1.2);
        double ringEase = 1.0 - Math.pow(1.0 - ringExpand, 3.0);
        AffineTransform origTx = g2.getTransform();

        g2.translate(cx, cy);
        g2.rotate(elapsedSec * 0.45);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double r1 = 128.0 * ringEase;
        g2.setColor(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 190));
        for (int i = 0; i < 4; i++) {
            g2.draw(new Arc2D.Double(-r1, -r1, r1 * 2, r1 * 2, i * 90 + 10, 62, Arc2D.OPEN));
        }

        g2.rotate(-elapsedSec * 0.85);
        double r2 = 96.0 * ringEase;
        g2.setColor(new Color(LIME.getRed(), LIME.getGreen(), LIME.getBlue(), 210));
        for (int i = 0; i < 3; i++) {
            g2.draw(new Arc2D.Double(-r2, -r2, r2 * 2, r2 * 2, i * 120 + 15, 78, Arc2D.OPEN));
        }

        // Rotating 3D Diamond Prism
        double prismAlpha = Math.min(1.0, Math.max(0.0, (elapsedSec - 0.3) / 1.0));
        double pSize = 54.0 * ringEase;
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(0, -pSize);
        diamond.lineTo(pSize, 0);
        diamond.lineTo(0, pSize);
        diamond.lineTo(-pSize, 0);
        diamond.closePath();
        g2.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), (int) (180 * prismAlpha)));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(diamond);
        g2.setTransform(origTx);

        // 3. Hero Emblem Materializes (t = 0.8s+)
        if (elapsedSec > 0.8) {
            float heroAlpha = (float) Math.min(1.0, (elapsedSec - 0.8) / 0.7) * globalAlpha;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, heroAlpha));
            CharacterRenderer.drawCharacter(g2, 1, cx, cy, 68.0, Maze.BOTTOM, elapsedSec, 0.0, elapsedSec > 2.4, CYAN);
        }

        // 4. Title Lockup ("MAZE MASTER" + light sweep + "PRECISION LABYRINTH")
        if (elapsedSec > 1.4) {
            double tProg = Math.min(1.0, (elapsedSec - 1.4) / 0.8);
            float tAlpha = (float) tProg * globalAlpha;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, tAlpha));

            double titleY = cy + 168.0 - (1.0 - tProg) * 14.0;
            Font titleFont = new Font("SansSerif", Font.BOLD, 42);
            g2.setFont(titleFont);
            String title = "MAZE MASTER";
            FontMetrics fm = g2.getFontMetrics();
            double tx = cx - fm.stringWidth(title) / 2.0;

            // Metallic gradient + moving sheen
            double sweepPhase = ((elapsedSec - 1.4) % 2.4) / 2.4;
            double sheenX = tx - 80 + sweepPhase * (fm.stringWidth(title) + 160);
            g2.setPaint(new GradientPaint(
                (float) sheenX - 40, (float) titleY, IVORY,
                (float) sheenX + 40, (float) titleY, CYAN
            ));
            g2.drawString(title, (float) tx, (float) titleY);

            if (elapsedSec > 1.9) {
                float subAlpha = (float) Math.min(1.0, (elapsedSec - 1.9) / 0.6) * globalAlpha;
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, subAlpha));
                g2.setFont(new Font("Monospaced", Font.BOLD, 14));
                g2.setColor(LIME);
                String sub = "P R E C I S I O N   L A B Y R I N T H";
                FontMetrics sfm = g2.getFontMetrics();
                g2.drawString(sub, (float) (cx - sfm.stringWidth(sub) / 2.0), (float) (titleY + 30));
            }
        }

        // 5. Skip Intro Pill (always visible & clickable)
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, globalAlpha));
        double bw = 152.0;
        double bh = 34.0;
        double bx = w - bw - 28.0;
        double by = h - bh - 24.0;
        skipBounds.setRect(bx, by, bw, bh);

        g2.setColor(skipHovered ? new Color(0x28, 0x30, 0x38, 235) : new Color(0x16, 0x1A, 0x1E, 210));
        g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 10, 10));
        g2.setColor(skipHovered ? LIME : new Color(0x3D, 0x46, 0x4F));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(bx, by, bw, bh, 10, 10));

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(IVORY);
        String skipLabel = "Skip Intro [Space]";
        FontMetrics bfm = g2.getFontMetrics();
        g2.drawString(
            skipLabel,
            (float) (bx + (bw - bfm.stringWidth(skipLabel)) / 2.0),
            (float) (by + (bh - bfm.getHeight()) / 2.0 + bfm.getAscent())
        );

        g2.dispose();
    }
}
