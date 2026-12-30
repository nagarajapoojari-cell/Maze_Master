package mazemaster;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manages lightweight Java2D particle systems: movement trails, ambient theme particles,
 * and victory bursts.
 */
public class GameEffects {

    private static final class Particle {
        double x;
        double y;
        double vx;
        double vy;
        final double size;
        final double lifetime;
        double age;
        final Color color;
        final boolean circular;

        Particle(double x, double y, double vx, double vy, double size, double lifetime, Color color, boolean circular) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.lifetime = lifetime;
            this.color = color;
            this.circular = circular;
        }
    }

    private final List<Particle> trailParticles = new ArrayList<>();
    private final List<Particle> victoryParticles = new ArrayList<>();
    private final List<Particle> ambientParticles = new ArrayList<>();
    private final Random random = new Random();

    public void spawnMoveTrail(double x, double y, Color color) {
        if (trailParticles.size() > 24) {
            trailParticles.remove(0);
        }
        double vx = (random.nextDouble() - 0.5) * 14.0;
        double vy = (random.nextDouble() - 0.5) * 14.0;
        trailParticles.add(new Particle(x, y, vx, vy, 4.5, 0.35, color, true));
    }

    public void spawnVictoryBurst(double cx, double cy, Color[] palette) {
        victoryParticles.clear();
        int count = 28;
        for (int i = 0; i < count; i++) {
            double angle = (2.0 * Math.PI * i / count) + (random.nextDouble() - 0.5) * 0.25;
            double speed = 55.0 + random.nextDouble() * 105.0;
            double size = 3.0 + random.nextDouble() * 3.8;
            double life = 0.65 + random.nextDouble() * 0.38;
            Color c = palette[i % palette.length];
            victoryParticles.add(new Particle(cx, cy, Math.cos(angle) * speed, Math.sin(angle) * speed, size, life, c, i % 2 == 0));
        }
    }

    public void update(double dt, int width, int height, MazeThemeManager.MazeTheme theme, boolean animationsEnabled) {
        if (dt <= 0) {
            return;
        }
        updateList(trailParticles, dt, 0.25);
        updateList(victoryParticles, dt, 0.18);

        if (!animationsEnabled || width <= 0 || height <= 0 || theme == null) {
            ambientParticles.clear();
            return;
        }

        if (ambientParticles.size() < 16 && random.nextDouble() < 0.25) {
            double ax = random.nextDouble() * width;
            double ay = theme.ambientType() == MazeThemeManager.AmbientType.EMBERS
                ? height - 10.0
                : (theme.ambientType() == MazeThemeManager.AmbientType.SPORES ? 10.0 : random.nextDouble() * height);
            double vx = (random.nextDouble() - 0.5) * 12.0;
            double vy = switch (theme.ambientType()) {
                case EMBERS -> -(18.0 + random.nextDouble() * 20.0);
                case SPORES -> 10.0 + random.nextDouble() * 14.0;
                default -> (random.nextDouble() - 0.5) * 8.0;
            };
            ambientParticles.add(new Particle(
                ax, ay, vx, vy,
                2.0 + random.nextDouble() * 2.2,
                2.5 + random.nextDouble() * 2.0,
                theme.portalPrimary(),
                true
            ));
        }
        updateList(ambientParticles, dt, 1.0);
    }

    private void updateList(List<Particle> list, double dt, double dampingBase) {
        if (list.isEmpty()) {
            return;
        }
        double damping = Math.pow(dampingBase, dt);
        list.removeIf(p -> {
            p.age += dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vx *= damping;
            p.vy *= damping;
            return p.age >= p.lifetime;
        });
    }

    public void clearAll() {
        trailParticles.clear();
        victoryParticles.clear();
        ambientParticles.clear();
    }

    public boolean hasActiveVictoryParticles() {
        return !victoryParticles.isEmpty();
    }

    public void paintAmbient(Graphics2D g2) {
        paintList(g2, ambientParticles, 0.28f);
    }

    public void paintTrails(Graphics2D g2) {
        paintList(g2, trailParticles, 0.48f);
    }

    public void paintVictoryBurst(Graphics2D g2) {
        paintList(g2, victoryParticles, 0.92f);
    }

    private void paintList(Graphics2D g2, List<Particle> list, float maxAlpha) {
        if (list.isEmpty()) {
            return;
        }
        Composite original = g2.getComposite();
        for (Particle p : list) {
            float progress = (float) Math.max(0.0, Math.min(1.0, p.age / p.lifetime));
            float alpha = (1.0f - progress) * maxAlpha;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(p.color);
            double half = p.size * 0.5;
            if (p.circular) {
                g2.fill(new Ellipse2D.Double(p.x - half, p.y - half, p.size, p.size));
            } else {
                g2.fill(new Rectangle2D.Double(p.x - half, p.y - half, p.size, p.size));
            }
        }
        g2.setComposite(original);
    }
}
