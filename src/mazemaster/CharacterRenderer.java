package mazemaster;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Renders 15 original pixel-art miniature superhero characters using Java2D
 * with directional facing, walking animation, idle breathing, and victory pose.
 */
public class CharacterRenderer {

    public enum CrestStyle {
        CORE, STAR, BOLT, FIST, VISOR, ORBIT, CLAW, RUNE, CRYSTAL, ANTENNA, SHADOW, FLAME, QUANTUM, SUN, CROWN
    }

    public record CharacterProfile(
        int levelNumber,
        String name,
        String title,
        Color primarySuit,
        Color secondarySuit,
        Color accentColor,
        Color visorColor,
        boolean hasCape,
        boolean hasShield,
        boolean hasCowlEars,
        CrestStyle crestStyle
    ) {}

    private static final Color PIXEL_OUTLINE = new Color(0x0D, 0x0F, 0x12);

    private static final List<CharacterProfile> PROFILES = List.of(
        // Levels 1-5: Space / Galaxy Heroes
        new CharacterProfile(1, "Aegis Mk-I", "Armoured Tech Hero", new Color(0xD1, 0x41, 0x38), new Color(0xE2, 0xB8, 0x42), new Color(0x52, 0xC4, 0xF0), new Color(0xA6, 0xEE, 0xFF), false, false, false, CrestStyle.CORE),
        new CharacterProfile(2, "Vanguard", "Shield-Bearing Hero", new Color(0x2D, 0x56, 0x94), new Color(0xD8, 0xE0, 0xEA), new Color(0xD1, 0x41, 0x38), new Color(0xF5, 0xE2, 0xC8), false, true, false, CrestStyle.STAR),
        new CharacterProfile(3, "Voltstrike", "Thunder Warrior", new Color(0x2F, 0x3A, 0x5C), new Color(0xC4, 0x3E, 0x3E), new Color(0xE2, 0xB8, 0x42), new Color(0xFF, 0xEC, 0x8A), true, false, false, CrestStyle.BOLT),
        new CharacterProfile(4, "Nova Scout", "Cosmic Explorer", new Color(0x2E, 0x6E, 0x7E), new Color(0xE2, 0xE6, 0xEE), new Color(0x6C, 0xE0, 0x8A), new Color(0xB8, 0xFF, 0xCA), false, false, false, CrestStyle.ORBIT),
        new CharacterProfile(5, "Astral Knight", "Cosmic Hero", new Color(0x46, 0x33, 0x7A), new Color(0xE2, 0xB8, 0x42), new Color(0xA8, 0x82, 0xDD), new Color(0xFF, 0xE8, 0x9E), true, false, false, CrestStyle.STAR),

        // Levels 6-10: Jungle / Ancient Temple Heroes
        new CharacterProfile(6, "Canopy Blade", "Jungle Warrior", new Color(0x3D, 0x7A, 0x44), new Color(0x8C, 0x62, 0x39), new Color(0xA7, 0xC9, 0x57), new Color(0xE8, 0xF5, 0xB8), false, false, false, CrestStyle.FIST),
        new CharacterProfile(7, "Obsidian Claw", "Panther Warrior", new Color(0x2B, 0x2F, 0x3B), new Color(0x4E, 0x56, 0x69), new Color(0x47, 0xC4, 0x96), new Color(0x9E, 0xFF, 0xDD), false, false, true, CrestStyle.CLAW),
        new CharacterProfile(8, "Arcane Warden", "Temple Guardian", new Color(0x3E, 0x4A, 0x82), new Color(0xD9, 0xA4, 0x41), new Color(0x47, 0xA8, 0x96), new Color(0x9A, 0xF5, 0xE3), true, false, false, CrestStyle.RUNE),
        new CharacterProfile(9, "Sunward", "Relic Shield Hero", new Color(0xB8, 0x7C, 0x2E), new Color(0xE6, 0xDC, 0xB8), new Color(0xE2, 0xB8, 0x42), new Color(0xFF, 0xF0, 0xB3), false, true, false, CrestStyle.SUN),
        new CharacterProfile(10, "Jade Sentinel", "Temple Champion", new Color(0x28, 0x6E, 0x5A), new Color(0xD9, 0xA4, 0x41), new Color(0x88, 0xC4, 0x4D), new Color(0xD8, 0xFF, 0xA8), true, false, false, CrestStyle.CRYSTAL),

        // Levels 11-13: Volcanic / Lava Heroes
        new CharacterProfile(11, "Umbra Forge", "Shadow Warrior", new Color(0x3A, 0x26, 0x4F), new Color(0x63, 0x42, 0x85), new Color(0xE0, 0x7A, 0x38), new Color(0xFF, 0xB8, 0x8A), true, false, false, CrestStyle.SHADOW),
        new CharacterProfile(12, "Pyro Forge", "Magma Hero", new Color(0xC8, 0x42, 0x2E), new Color(0x36, 0x28, 0x25), new Color(0xF0, 0x90, 0x3C), new Color(0xFF, 0xD8, 0x82), false, false, false, CrestStyle.FLAME),
        new CharacterProfile(13, "Caldera Titan", "Volcanic Champion", new Color(0x7A, 0x2A, 0x28), new Color(0xE2, 0xB8, 0x42), new Color(0xE0, 0x52, 0x38), new Color(0xFF, 0xE6, 0x99), true, true, false, CrestStyle.CROWN),

        // Levels 14-15: Futuristic Cyberpunk Heroes
        new CharacterProfile(14, "Phasewalker", "Futuristic Cyber Hero", new Color(0x22, 0x74, 0x7E), new Color(0x1B, 0x25, 0x2E), new Color(0xD9, 0x5B, 0x96), new Color(0x96, 0xFA, 0xF0), false, false, false, CrestStyle.QUANTUM),
        new CharacterProfile(15, "Apex Cyber", "Ultimate Cyber Champion", new Color(0x28, 0x24, 0x36), new Color(0xE2, 0xB8, 0x42), new Color(0x4E, 0xC8, 0xF0), new Color(0xFF, 0xEC, 0x99), true, true, false, CrestStyle.CROWN)
    );

    public static CharacterProfile getProfileForLevel(int levelNumber) {
        if (levelNumber >= 1 && levelNumber <= PROFILES.size()) {
            return PROFILES.get(levelNumber - 1);
        }
        return PROFILES.get(0);
    }

    public static void drawCharacter(
        Graphics2D g2,
        int levelNumber,
        double cx,
        double cy,
        double cellSize,
        int facingDir,
        double timeSec,
        double walkPhase,
        boolean victoryPose,
        Color glowColor
    ) {
        CharacterProfile profile = getProfileForLevel(levelNumber);
        double figSize = Math.max(10.0, cellSize * 0.72);

        // Subtle under-glow for visibility
        if (glowColor != null) {
            Composite orig = g2.getComposite();
            float glowAlpha = victoryPose ? 0.50f : 0.30f;
            float radius = (float) (figSize * 0.68);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, glowAlpha));
            RadialGradientPaint glow = new RadialGradientPaint(
                new Point2D.Double(cx, cy + figSize * 0.08),
                radius,
                new float[] {0.0f, 1.0f},
                new Color[] {glowColor, new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), 0)}
            );
            g2.setPaint(glow);
            g2.fill(new Ellipse2D.Double(cx - radius, cy + figSize * 0.08 - radius, radius * 2.0, radius * 2.0));
            g2.setComposite(orig);
        }

        AffineTransform origTx = g2.getTransform();

        double breathScaleY = 1.0 + 0.03 * Math.sin(timeSec * 3.2);
        double walkBob = walkPhase > 0.0 ? Math.abs(Math.sin(walkPhase * Math.PI)) * (figSize * 0.09) : 0.0;
        double victoryHop = victoryPose ? Math.abs(Math.sin(timeSec * 6.0)) * (figSize * 0.14) : 0.0;

        // 3D Ground shadow on the maze floor (stays anchored while character bobs)
        double shadowScale = 1.0 - Math.min(0.25, (walkBob + victoryHop) / figSize);
        g2.setColor(new Color(0, 0, 0, 115));
        g2.fill(new Ellipse2D.Double(
            cx - figSize * 0.34 * shadowScale,
            cy + figSize * 0.32,
            figSize * 0.68 * shadowScale,
            figSize * 0.20 * shadowScale
        ));

        g2.translate(cx, cy - walkBob - victoryHop - figSize * 0.06);
        g2.scale(1.0, breathScaleY);

        double u = figSize / 12.0; // unit size
        boolean stepAlt = walkPhase > 0.0 && Math.sin(walkPhase * Math.PI * 2.0) >= 0;
        double visorShift = facingDir == Maze.RIGHT ? 0.8 * u : (facingDir == Maze.LEFT ? -0.8 * u : 0.0);

        Color suitLit = profile.primarySuit().brighter();
        Color suitMid = profile.primarySuit();
        Color suitDark = profile.primarySuit().darker();
        Color secLit = profile.secondarySuit().brighter();
        Color secDark = profile.secondarySuit().darker();

        // 3D Flowing Cape behind torso
        if (profile.hasCape()) {
            g2.setPaint(new GradientPaint(
                (float) (-4 * u), (float) (-1 * u), profile.secondarySuit(),
                (float) (4 * u), (float) (4.5 * u), secDark.darker()
            ));
            g2.fill(new RoundRectangle2D.Double(-4.3 * u, -1.0 * u, 8.6 * u, 5.4 * u, 2.2 * u, 2.2 * u));
        }

        // 3D Legs / Boots with walking stride
        double leftLegY = (walkPhase > 0.0 && !stepAlt) ? 2.8 * u : 3.2 * u;
        double rightLegY = (walkPhase > 0.0 && stepAlt) ? 2.8 * u : 3.2 * u;
        draw3DBox(g2, -2.5 * u, leftLegY, 2.0 * u, 2.2 * u, 0.8 * u, secLit, secDark);
        draw3DBox(g2, 0.5 * u, rightLegY, 2.0 * u, 2.2 * u, 0.8 * u, secLit, secDark);

        // 3D Torso (cylindrical/beveled gradient)
        g2.setPaint(new GradientPaint(
            (float) (-3 * u), (float) (-0.5 * u), suitLit,
            (float) (3 * u), (float) (3.4 * u), suitDark
        ));
        g2.fill(new RoundRectangle2D.Double(-3.1 * u, -0.4 * u, 6.2 * u, 3.8 * u, 1.5 * u, 1.5 * u));
        g2.setColor(PIXEL_OUTLINE);
        g2.setStroke(new BasicStroke((float) Math.max(1.0, u * 0.28)));
        g2.draw(new RoundRectangle2D.Double(-3.1 * u, -0.4 * u, 6.2 * u, 3.8 * u, 1.5 * u, 1.5 * u));

        // Belt & 3D Chest Crest
        g2.setColor(profile.secondarySuit());
        g2.fill(new Rectangle2D.Double(-2.9 * u, 2.2 * u, 5.8 * u, 0.9 * u));
        g2.setPaint(new RadialGradientPaint(
            new Point2D.Double(-0.2 * u, 0.8 * u),
            (float) (1.3 * u),
            new float[] {0.0f, 1.0f},
            new Color[] {profile.accentColor().brighter(), profile.accentColor().darker()}
        ));
        g2.fill(new Ellipse2D.Double(-1.0 * u, 0.1 * u, 2.0 * u, 1.8 * u));

        // 3D Arms
        double leftArmY = victoryPose ? -2.2 * u : (stepAlt ? -0.4 * u : 0.4 * u);
        double rightArmY = victoryPose ? -2.2 * u : (stepAlt ? 0.4 * u : -0.4 * u);
        draw3DBox(g2, -4.6 * u, leftArmY, 1.5 * u, 2.7 * u, 0.7 * u, suitMid, suitDark);
        draw3DBox(g2, 3.1 * u, rightArmY, 1.5 * u, 2.7 * u, 0.7 * u, suitMid, suitDark);

        // 3D Beveled Shield
        if (profile.hasShield()) {
            double sx = facingDir == Maze.LEFT ? -5.3 * u : 2.9 * u;
            g2.setPaint(new GradientPaint(
                (float) sx, (float) (-0.5 * u), profile.accentColor().brighter(),
                (float) (sx + 2.5 * u), (float) (3.2 * u), profile.accentColor().darker()
            ));
            g2.fill(new RoundRectangle2D.Double(sx, -0.5 * u, 2.6 * u, 3.6 * u, 1.2 * u, 1.2 * u));
            g2.setColor(profile.secondarySuit());
            g2.fill(new Ellipse2D.Double(sx + 0.75 * u, 0.7 * u, 1.1 * u, 1.1 * u));
        }

        // Cowl ears or 3D Crown
        if (profile.hasCowlEars()) {
            draw3DBox(g2, -3.2 * u, -5.8 * u, 1.4 * u, 1.6 * u, 0.5 * u, suitLit, suitDark);
            draw3DBox(g2, 1.8 * u, -5.8 * u, 1.4 * u, 1.6 * u, 0.5 * u, suitLit, suitDark);
        } else if (profile.crestStyle() == CrestStyle.CROWN) {
            draw3DBox(g2, -1.8 * u, -5.7 * u, 3.6 * u, 1.2 * u, 0.5 * u, secLit, secDark);
        }

        // 3D Spherical Helmet / Head
        g2.setPaint(new RadialGradientPaint(
            new Point2D.Double(-1.0 * u, -3.4 * u),
            (float) (3.6 * u),
            new float[] {0.0f, 0.65f, 1.0f},
            new Color[] {suitLit, suitMid, suitDark}
        ));
        g2.fill(new RoundRectangle2D.Double(-3.3 * u, -4.8 * u, 6.6 * u, 4.6 * u, 2.4 * u, 2.4 * u));
        g2.setColor(PIXEL_OUTLINE);
        g2.draw(new RoundRectangle2D.Double(-3.3 * u, -4.8 * u, 6.6 * u, 4.6 * u, 2.4 * u, 2.4 * u));

        // 3D Glossy Visor / Eyes
        if (facingDir != Maze.TOP) {
            double vx = -2.2 * u + visorShift;
            g2.setPaint(new GradientPaint(
                (float) vx, (float) (-3.4 * u), profile.visorColor().brighter(),
                (float) (vx + 4.4 * u), (float) (-1.8 * u), profile.visorColor().darker()
            ));
            g2.fill(new RoundRectangle2D.Double(vx, -3.3 * u, 4.4 * u, 1.6 * u, 0.8 * u, 0.8 * u));
            // Specular highlight streak on visor
            g2.setColor(new Color(255, 255, 255, 165));
            g2.fill(new RoundRectangle2D.Double(vx + 0.5 * u, -3.05 * u, 2.0 * u, 0.4 * u, 0.3 * u, 0.3 * u));
        } else {
            g2.setColor(profile.accentColor());
            g2.fill(new RoundRectangle2D.Double(-1.2 * u, -3.3 * u, 2.4 * u, 0.9 * u, 0.5 * u, 0.5 * u));
        }

        g2.setTransform(origTx);
    }

    private static void draw3DBox(
        Graphics2D g2,
        double x,
        double y,
        double w,
        double h,
        double r,
        Color lit,
        Color dark
    ) {
        g2.setPaint(new GradientPaint((float) x, (float) y, lit, (float) (x + w), (float) (y + h), dark));
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, r, r));
        g2.setColor(PIXEL_OUTLINE);
        g2.draw(new RoundRectangle2D.Double(x, y, w, h, r, r));
    }

    public static void drawPortrait(Graphics2D g2, int levelNumber, double cx, double cy, double size) {
        drawCharacter(g2, levelNumber, cx, cy, size, Maze.BOTTOM, 0.0, 0.0, false, null);
    }

    private static void px(Graphics2D g2, double ox, double oy, double p, int gx, int gy, int gw, int gh) {
        g2.fill(new Rectangle2D.Double(ox + gx * p, oy + gy * p, gw * p + 0.35, gh * p + 0.35));
    }
}
