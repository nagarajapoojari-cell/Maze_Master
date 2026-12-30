package mazemaster;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;

/**
 * Manages user preferences (sound effects, music, animations) with local persistence
 * and low-latency pre-rendered Java Sound Clip feedback + ambient background music.
 */
public class SettingsManager {

    private static final float SAMPLE_RATE = 44100f;
    private static final AudioFormat PCM_FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private static final int STEP_POOL_SIZE = 3;

    private final Path storagePath;
    private final ExecutorService audioExecutor;
    private final ExecutorService ioExecutor;

    private boolean soundEnabled = true;
    private boolean musicEnabled = true;
    private boolean animationsEnabled = true;
    private boolean ecoMode = false;
    private String gameName = "MAZE MASTER";
    private String player1Name = "Player 1";
    private String player2Name = "Player 2";
    private int player1Hero = 1;
    private int player2Hero = 2;
    private boolean introSeen = false;

    private final Clip[] stepClips = new Clip[STEP_POOL_SIZE];
    private int stepClipIndex = 0;
    private Clip victoryClip;
    private Clip unlockClip;
    private Clip introClip;
    private Clip musicClip;
    private volatile boolean audioInitialized = false;

    public SettingsManager() {
        this(resolveDefaultStoragePath());
    }

    public SettingsManager(Path storagePath) {
        this.storagePath = storagePath;
        this.audioExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "mazemaster-audio");
            t.setDaemon(true);
            return t;
        });
        this.ioExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "mazemaster-settings-io");
            t.setDaemon(true);
            return t;
        });
        loadFromDisk();
        audioExecutor.submit(this::initAudioClips);
    }

    public static Path resolveDefaultStoragePath() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path baseDir;
        if (localAppData != null && !localAppData.isBlank()) {
            baseDir = Paths.get(localAppData);
        } else {
            baseDir = Paths.get(System.getProperty("user.home"), ".local", "share");
        }
        return baseDir.resolve("MazeMaster").resolve("settings.dat");
    }

    public synchronized boolean isSoundEnabled() {
        return soundEnabled;
    }

    public synchronized void setSoundEnabled(boolean soundEnabled) {
        this.soundEnabled = soundEnabled;
        saveAsync();
    }

    public synchronized boolean isMusicEnabled() {
        return musicEnabled;
    }

    public synchronized void setMusicEnabled(boolean musicEnabled) {
        this.musicEnabled = musicEnabled;
        saveAsync();
        final boolean enable = musicEnabled;
        audioExecutor.submit(() -> updateMusicPlayback(enable));
    }

    public synchronized boolean isAnimationsEnabled() {
        return animationsEnabled;
    }

    public synchronized void setAnimationsEnabled(boolean animationsEnabled) {
        this.animationsEnabled = animationsEnabled;
        saveAsync();
    }

    public synchronized boolean isEcoMode() {
        return ecoMode;
    }

    public synchronized void setEcoMode(boolean ecoMode) {
        this.ecoMode = ecoMode;
        saveAsync();
    }

    public synchronized String getGameName() {
        return gameName;
    }

    public synchronized void setGameName(String gameName) {
        if (gameName != null && !gameName.isBlank()) {
            this.gameName = gameName.trim();
            saveAsync();
        }
    }

    public synchronized String getPlayer1Name() {
        return player1Name;
    }

    public synchronized void setPlayer1Name(String player1Name) {
        if (player1Name != null && !player1Name.isBlank()) {
            this.player1Name = player1Name.trim();
            saveAsync();
        }
    }

    public synchronized String getPlayer2Name() {
        return player2Name;
    }

    public synchronized void setPlayer2Name(String player2Name) {
        if (player2Name != null && !player2Name.isBlank()) {
            this.player2Name = player2Name.trim();
            saveAsync();
        }
    }

    public synchronized int getPlayer1Hero() {
        return player1Hero;
    }

    public synchronized void setPlayer1Hero(int player1Hero) {
        if (player1Hero >= 1 && player1Hero <= 15) {
            this.player1Hero = player1Hero;
            saveAsync();
        }
    }

    public synchronized int getPlayer2Hero() {
        return player2Hero;
    }

    public synchronized void setPlayer2Hero(int player2Hero) {
        if (player2Hero >= 1 && player2Hero <= 15) {
            this.player2Hero = player2Hero;
            saveAsync();
        }
    }

    public synchronized boolean isIntroSeen() {
        return introSeen;
    }

    public synchronized void setIntroSeen(boolean introSeen) {
        this.introSeen = introSeen;
        saveAsync();
    }

    public void playStepSound() {
        if (!isSoundEnabled() || !audioInitialized) {
            return;
        }
        Clip clip = stepClips[stepClipIndex];
        stepClipIndex = (stepClipIndex + 1) % STEP_POOL_SIZE;
        triggerClip(clip);
    }

    public void playVictorySound() {
        if (!isSoundEnabled() || !audioInitialized) {
            return;
        }
        triggerClip(victoryClip);
    }

    public void playUnlockSound() {
        if (!isSoundEnabled() || !audioInitialized) {
            return;
        }
        triggerClip(unlockClip);
    }

    public void playIntroSound() {
        if (!isSoundEnabled() || !audioInitialized) {
            return;
        }
        triggerClip(introClip);
    }

    private void triggerClip(Clip clip) {
        if (clip == null) {
            return;
        }
        try {
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
            clip.start();
        } catch (IllegalStateException | SecurityException ignored) {
            // Graceful fallback
        }
    }

    private void initAudioClips() {
        try {
            byte[] stepPcm = synthesizeToneSequence(new double[][] {
                {540.0, 26.0, 0.14}
            });
            for (int i = 0; i < STEP_POOL_SIZE; i++) {
                stepClips[i] = createClip(stepPcm);
            }

            victoryClip = createClip(synthesizeToneSequence(new double[][] {
                {523.25, 90.0, 0.22},
                {659.25, 90.0, 0.22},
                {783.99, 110.0, 0.24},
                {1046.50, 210.0, 0.24}
            }));

            unlockClip = createClip(synthesizeToneSequence(new double[][] {
                {587.33, 85.0, 0.20},
                {880.00, 160.0, 0.22}
            }));

            introClip = createClip(synthesizeIntroSwell());
            musicClip = createClip(synthesizeAmbientLoop());
            audioInitialized = true;

            if (isMusicEnabled()) {
                updateMusicPlayback(true);
            }
        } catch (Exception ignored) {
            // Graceful silent fallback if audio device is unavailable
        }
    }

    private void updateMusicPlayback(boolean enable) {
        if (musicClip == null) {
            return;
        }
        try {
            if (enable) {
                if (!musicClip.isRunning()) {
                    musicClip.setFramePosition(0);
                    musicClip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            } else {
                if (musicClip.isRunning()) {
                    musicClip.stop();
                }
            }
        } catch (IllegalStateException | SecurityException ignored) {
            // Ignore audio state errors
        }
    }

    private Clip createClip(byte[] pcmData) throws LineUnavailableException {
        Clip clip = AudioSystem.getClip();
        clip.open(PCM_FORMAT, pcmData, 0, pcmData.length);
        return clip;
    }

    private byte[] synthesizeToneSequence(double[][] notes) {
        int totalSamples = 0;
        for (double[] note : notes) {
            totalSamples += (int) (note[1] * SAMPLE_RATE / 1000.0);
        }
        byte[] pcm = new byte[totalSamples * 2];
        int sampleOffset = 0;

        for (double[] note : notes) {
            double freq = note[0];
            int count = (int) (note[1] * SAMPLE_RATE / 1000.0);
            double vol = note[2];
            int attackSamples = Math.max(1, Math.min(count / 6, (int) (0.004 * SAMPLE_RATE)));

            for (int i = 0; i < count; i++) {
                double attack = i < attackSamples ? (double) i / attackSamples : 1.0;
                double decay = Math.pow(1.0 - (double) i / count, 1.3);
                double env = attack * decay;
                double angle = 2.0 * Math.PI * i * freq / SAMPLE_RATE;
                double wave = 0.75 * Math.sin(angle) + 0.25 * Math.sin(angle * 2.0);
                short sample = (short) Math.max(-32767, Math.min(32767, wave * 32767.0 * vol * env));
                int idx = (sampleOffset + i) * 2;
                pcm[idx] = (byte) (sample & 0xFF);
                pcm[idx + 1] = (byte) ((sample >> 8) & 0xFF);
            }
            sampleOffset += count;
        }
        return pcm;
    }

    /**
     * Synthesizes a 12.8-second seamless ambient background music loop
     * (warm arpeggiated melody + soft bass pulse in A minor / C major).
     */
    private byte[] synthesizeAmbientLoop() {
        double stepSec = 0.40;
        int steps = 32; // 32 * 0.40s = 12.8 seconds seamless loop
        int stepSamples = (int) (stepSec * SAMPLE_RATE);
        int totalSamples = steps * stepSamples;
        byte[] pcm = new byte[totalSamples * 2];

        // Gentle arpeggio notes (Hz) across Am - F - C - G progression
        double[] melody = {
            220.00, 261.63, 329.63, 392.00, 329.63, 261.63, 220.00, 329.63,
            174.61, 220.00, 261.63, 349.23, 261.63, 220.00, 174.61, 261.63,
            261.63, 329.63, 392.00, 523.25, 392.00, 329.63, 261.63, 392.00,
            196.00, 246.94, 293.66, 392.00, 293.66, 246.94, 196.00, 293.66
        };
        double[] bass = {
            110.00, 110.00, 110.00, 110.00, 110.00, 110.00, 110.00, 110.00,
            87.31,  87.31,  87.31,  87.31,  87.31,  87.31,  87.31,  87.31,
            130.81, 130.81, 130.81, 130.81, 130.81, 130.81, 130.81, 130.81,
            98.00,  98.00,  98.00,  98.00,  98.00,  98.00,  98.00,  98.00
        };

        for (int s = 0; s < steps; s++) {
            double mf = melody[s];
            double bf = bass[s];
            for (int i = 0; i < stepSamples; i++) {
                double t = (double) i / SAMPLE_RATE;
                double u = (double) i / stepSamples;
                double melEnv = Math.min(1.0, u * 12.0) * Math.pow(1.0 - u, 1.5);
                double bassEnv = Math.min(1.0, u * 8.0) * (0.45 + 0.55 * (1.0 - u));

                double melWave = Math.sin(2.0 * Math.PI * mf * t) * 0.7
                               + Math.sin(4.0 * Math.PI * mf * t) * 0.15;
                double bassWave = Math.sin(2.0 * Math.PI * bf * t);

                double mixed = melWave * 0.065 * melEnv + bassWave * 0.055 * bassEnv;
                short sample = (short) Math.max(-32767, Math.min(32767, mixed * 32767.0));
                int idx = (s * stepSamples + i) * 2;
                pcm[idx] = (byte) (sample & 0xFF);
                pcm[idx + 1] = (byte) ((sample >> 8) & 0xFF);
            }
        }
        return pcm;
    }

    /**
     * Synthesizes a 3.8-second PlayStation-inspired warm harmonic startup swell.
     */
    private byte[] synthesizeIntroSwell() {
        double durationSec = 3.8;
        int totalSamples = (int) (durationSec * SAMPLE_RATE);
        byte[] pcm = new byte[totalSamples * 2];
        double[] freqs = {65.41, 130.81, 196.00, 261.63, 329.63, 493.88}; // C2 C3 G3 C4 E4 B4
        double[] gains = {0.18,  0.14,   0.11,   0.10,   0.08,   0.07};

        for (int i = 0; i < totalSamples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double u = t / durationSec;
            double env = Math.min(1.0, u * 4.5) * Math.pow(1.0 - u, 1.35);
            double mix = 0.0;
            for (int f = 0; f < freqs.length; f++) {
                double delay = f * 0.14;
                if (t >= delay) {
                    double lt = t - delay;
                    double lEnv = Math.min(1.0, lt * 3.0);
                    mix += Math.sin(2.0 * Math.PI * freqs[f] * t) * gains[f] * lEnv;
                }
            }
            short sample = (short) Math.max(-32767, Math.min(32767, mix * env * 32767.0));
            int idx = i * 2;
            pcm[idx] = (byte) (sample & 0xFF);
            pcm[idx + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        return pcm;
    }

    private synchronized void loadFromDisk() {
        if (!Files.exists(storagePath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(storagePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line == null || line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.trim().split("=", 2);
                if (parts.length != 2) {
                    continue;
                }
                switch (parts[0]) {
                    case "sound" -> soundEnabled = Boolean.parseBoolean(parts[1]);
                    case "music" -> musicEnabled = Boolean.parseBoolean(parts[1]);
                    case "animations" -> animationsEnabled = Boolean.parseBoolean(parts[1]);
                    case "ecoMode" -> ecoMode = Boolean.parseBoolean(parts[1]);
                    case "gameName" -> {
                        if (!parts[1].isBlank()) gameName = parts[1].trim();
                    }
                    case "player1Name" -> {
                        if (!parts[1].isBlank()) player1Name = parts[1].trim();
                    }
                    case "player2Name" -> {
                        if (!parts[1].isBlank()) player2Name = parts[1].trim();
                    }
                    case "player1Hero" -> {
                        try {
                            int h = Integer.parseInt(parts[1].trim());
                            if (h >= 1 && h <= 15) player1Hero = h;
                        } catch (NumberFormatException ignored) { }
                    }
                    case "player2Hero" -> {
                        try {
                            int h = Integer.parseInt(parts[1].trim());
                            if (h >= 1 && h <= 15) player2Hero = h;
                        } catch (NumberFormatException ignored) { }
                    }
                    case "introSeen" -> introSeen = Boolean.parseBoolean(parts[1]);
                    default -> { }
                }
            }
        } catch (IOException | SecurityException ignored) {
            // Keep defaults
        }
    }

    private synchronized void saveAsync() {
        List<String> lines = List.of(
            "# MAZE MASTER SETTINGS v1",
            "sound=" + soundEnabled,
            "music=" + musicEnabled,
            "animations=" + animationsEnabled,
            "ecoMode=" + ecoMode,
            "gameName=" + gameName,
            "player1Name=" + player1Name,
            "player2Name=" + player2Name,
            "player1Hero=" + player1Hero,
            "player2Hero=" + player2Hero,
            "introSeen=" + introSeen
        );
        ioExecutor.submit(() -> {
            try {
                Path parent = storagePath.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Path tmp = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
                Files.write(tmp, lines, StandardCharsets.UTF_8);
                Files.move(tmp, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ignored) {
                try {
                    Path tmp = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
                    if (Files.exists(tmp)) {
                        Files.move(tmp, storagePath, StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException ignored2) {
                    // Ignore write errors
                }
            }
        });
    }
}
