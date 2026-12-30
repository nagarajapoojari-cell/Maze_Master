package mazemaster;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/**
 * Renders the animated circular exit portal with rotating outer energy rings,
 * pulsating central light, and proximity brightness boost.
 */
public class PortalRenderer {

    public static void drawPortal(
        Graphics2D g2,
        double cx,
        double cy,
        double cellSize,
        double timeSec,
        double proximityBoost,
        MazeThemeManager.MazeTheme theme
    ) {
        Color primary = theme.portalPrimary();
        Color secondary = theme.portalSecondary();

        double pulse = 0.88 + 0.12 * Math.sin(timeSec * 4.2);
        double boost = 1.0 + 0.25 * Math.max(0.0, Math.min(1.0, proximityBoost));
        double baseRadius = Math.max(5.0, cellSize * 0.37 * pulse * boost);

        Composite origComp = g2.getComposite();
        AffineTransform origTx = g2.getTransform();

        // Outer ambient radial aura
        float auraRadius = (float) (baseRadius * 1.65);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(0.85, 0.45 + 0.3 * proximityBoost)));
        RadialGradientPaint aura = new RadialGradientPaint(
            new Point2D.Double(cx, cy),
            auraRadius,
            new float[] {0.0f, 0.6f, 1.0f},
            new Color[] {
                primary,
                new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 95),
                new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 0)
            }
        );
        g2.setPaint(aura);
        g2.fill(new Ellipse2D.Double(cx - auraRadius, cy - auraRadius, auraRadius * 2.0, auraRadius * 2.0));

        // Rotating outer segmented energy ring
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
        g2.translate(cx, cy);
        g2.rotate(timeSec * 1.4);
        g2.setColor(primary);
        g2.setStroke(new BasicStroke((float) Math.max(1.5, cellSize * 0.075), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double outerR = baseRadius * 1.05;
        for (int i = 0; i < 3; i++) {
            double startAngle = i * 120.0;
            g2.draw(new Arc2D.Double(-outerR, -outerR, outerR * 2.0, outerR * 2.0, startAngle, 78.0, Arc2D.OPEN));
        }

        // Counter-rotating inner ring
        g2.rotate(-timeSec * 2.6);
        g2.setColor(secondary);
        g2.setStroke(new BasicStroke((float) Math.max(1.2, cellSize * 0.055), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double innerR = baseRadius * 0.68;
        for (int i = 0; i < 2; i++) {
            double startAngle = i * 180.0;
            g2.draw(new Arc2D.Double(-innerR, -innerR, innerR * 2.0, innerR * 2.0, startAngle, 110.0, Arc2D.OPEN));
        }
        g2.setTransform(origTx);

        // Pulsating central core
        double coreR = baseRadius * 0.36;
        g2.setColor(new Color(0xF5, 0xF3, 0xEC));
        g2.fill(new Ellipse2D.Double(cx - coreR, cy - coreR, coreR * 2.0, coreR * 2.0));

        g2.setComposite(origComp);
    }
}
