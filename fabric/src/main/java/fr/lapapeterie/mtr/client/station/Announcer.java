package fr.lapapeterie.mtr.client.station;

import com.google.gson.JsonObject;
import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Annonces de gare : carillon (original) puis voix de synthese, comme dans La Papeterie - ColonyLife :
 *  1) Piper (voix neuronale, hors ligne) cherche dans .minecraft/lapapeterie_mtr/ puis .minecraft/colonylife/
 *     (piper/piper.exe + voices/fr_FR-siwis-medium.onnx) ;
 *  2) sinon les voix Windows.
 * Le son est joue localement par chaque client, avec un volume selon la distance au detecteur.
 */
public final class Announcer {
    private static final String VOICE = "fr_FR-siwis-medium";
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LaPapeterie-MTR-annonces");
        t.setDaemon(true);
        return t;
    });
    private static Process win;
    private static BufferedWriter winIn;
    private static BufferedReader winOut;
    /** Un processus Piper par voix : {Process, entree, sortie}. */
    private static final java.util.Map<String, Object[]> PIPERS = new java.util.HashMap<>();
    private static boolean piperFailed, winFailed, warned;
    private static Path dir;
    private static int counter;

    /** Ecoute du jingle dans l ecran de reglage. */
    public static void preview(int jingle) {
        WORKER.submit(() -> {
            try {
                if (jingle > 0) playAt(chime(jingle), 1f);
            } catch (Exception ignored) {
            }
        });
    }

    /** Annonce recue du serveur : sort des haut-parleurs de la gare choisie ("" = gare du detecteur). */
    public static void say(String text, int jingle, String station, String voice, BlockPos detector) {
        String target = station.isEmpty() && detector != null ? StationData.stationName(detector) : station;
        WORKER.submit(() -> {
            try {
                if (dir == null) dir = Files.createTempDirectory("lapapeterie_mtr");
                Path f = dir.resolve("a" + (counter++ % 4) + ".wav");
                Files.deleteIfExists(f);
                boolean spoken = piperSay(text, voice, f) || winSay(text, f);
                if (jingle > 0) play(chime(jingle), target, detector);
                if (spoken) play(Files.readAllBytes(f), target, detector);
                if (!spoken && !warned) {
                    warned = true;
                    Minecraft.getInstance().execute(() -> {
                        if (Minecraft.getInstance().player != null)
                            Minecraft.getInstance().player.sendSystemMessage(Component.literal("§e[MTR] Annonce : " + text));
                    });
                }
            } catch (Exception e) {
                LaPapeterieMTR.LOG.warn("Annonce de gare impossible", e);
            }
        });
    }

    private static Path base() {
        Path own = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("lapapeterie_mtr");
        if (Files.exists(own.resolve("piper/piper.exe"))) return own;
        return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("colonylife");
    }

    /** Voix Piper installees (dossier voices de ColonyLife ou de La Papeterie - MTR). */
    public static java.util.List<String> voices() {
        java.util.List<String> list = new java.util.ArrayList<>();
        try (var stream = Files.list(base().resolve("voices"))) {
            stream.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".onnx"))
                    .map(n -> n.substring(0, n.length() - 5)).sorted().forEach(list::add);
        } catch (IOException ignored) {
        }
        return list;
    }

    private static boolean piperSay(String text, String voice, Path out) {
        if (piperFailed) return false;
        try {
            Path base = base();
            String model = Files.exists(base.resolve("voices/" + voice + ".onnx")) ? voice : VOICE;
            Object[] pr = PIPERS.get(model);
            if (pr == null || !((Process) pr[0]).isAlive()) {
                Path exe = base.resolve("piper/piper.exe"), onnx = base.resolve("voices/" + model + ".onnx");
                if (!Files.exists(exe) || !Files.exists(onnx)) {
                    LaPapeterieMTR.LOG.info("Piper absent ({}), voix Windows utilisees", base);
                    piperFailed = true;
                    return false;
                }
                Process p = new ProcessBuilder(exe.toString(), "-m", onnx.toString(), "--json-input", "-q",
                        "--noise_scale", "0.4", "--noise_w", "0.5")
                        .directory(exe.getParent().toFile()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
                pr = new Object[]{p, new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8)),
                        new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))};
                PIPERS.put(model, pr);
            }
            JsonObject j = new JsonObject();
            j.addProperty("text", text);
            j.addProperty("length_scale", 1.08f);
            j.addProperty("output_file", out.toAbsolutePath().toString());
            BufferedWriter w = (BufferedWriter) pr[1];
            w.write(j.toString());
            w.newLine();
            w.flush();
            ((BufferedReader) pr[2]).readLine();
            return Files.exists(out) && Files.size(out) > 44;
        } catch (Exception e) {
            LaPapeterieMTR.LOG.warn("Piper en echec", e);
            piperFailed = true;
            return false;
        }
    }

    private static boolean winSay(String text, Path out) {
        if (winFailed || !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) return false;
        try {
            if (win == null || !win.isAlive()) {
                Path script = dir.resolve("tts.ps1");
                try (InputStream s = Announcer.class.getResourceAsStream("/assets/lapapeterie_mtr/tts.ps1")) {
                    Files.copy(s, script, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                win = new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString())
                        .redirectErrorStream(true).start();
                winIn = new BufferedWriter(new OutputStreamWriter(win.getOutputStream(), StandardCharsets.UTF_8));
                winOut = new BufferedReader(new InputStreamReader(win.getInputStream(), StandardCharsets.UTF_8));
                String ready = winOut.readLine();
                if (ready == null || !ready.startsWith("READY")) throw new IOException("TTS : " + ready);
            }
            String b64 = Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
            winIn.write("Microsoft Hortense\t+0%\t-5%\t" + out.toAbsolutePath() + "\t" + b64 + "\n");
            winIn.flush();
            String res = winOut.readLine();
            return res != null && res.startsWith("OK");
        } catch (IOException e) {
            LaPapeterieMTR.LOG.warn("Voix Windows indisponibles", e);
            winFailed = true;
            return false;
        }
    }

    /** Jingle original a quatre notes montantes (do - mi - sol - do), genere a la volee en WAV 16 bits mono. */
    private static byte[] chime(int jingle) throws IOException {
        int rate = 22050;
        double[] notes = fr.lapapeterie.mtr.station.Jingles.NOTES[jingle];
        int noteLen = (int) (rate * fr.lapapeterie.mtr.station.Jingles.NOTE_LENGTH[jingle]);
        short[] pcm = new short[noteLen * notes.length + rate / 4];
        for (int n = 0; n < notes.length; n++) {
            for (int i = 0; i < noteLen * 2 && n * noteLen + i < pcm.length; i++) {
                double t = i / (double) rate, env = Math.exp(-t * 3.2);
                double v = Math.sin(2 * Math.PI * notes[n] * t) * 0.6 + Math.sin(4 * Math.PI * notes[n] * t) * 0.15;
                int k = n * noteLen + i;
                pcm[k] = (short) Math.max(-32767, Math.min(32767, pcm[k] + v * env * 9000));
            }
        }
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        for (short s : pcm) { raw.write(s & 255); raw.write(s >> 8 & 255); }
        ByteArrayOutputStream wav = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(raw.toByteArray()),
                new AudioFormat(rate, 16, 1, true, false), pcm.length), AudioFileFormat.Type.WAVE, wav);
        return wav.toByteArray();
    }

    private static void play(byte[] wav, String station, BlockPos detector) throws Exception {
        if (detector == null) {
            playAt(wav, 1f);
            return;
        }
        // Son 3D, comme les enceintes de La Papeterie - CinemaTV : chaque haut-parleur de la gare a son volume
        // (distance), son panoramique (gauche/droite selon le regard) et son retard (343 m/s), recalcules en continu.
        java.util.List<BlockPos> speakers = new java.util.ArrayList<>();
        for (BlockPos sp : fr.lapapeterie.mtr.station.SpeakerBlockEntity.CLIENT_SPEAKERS) {
            boolean same = station != null ? station.equals(StationData.stationName(sp)) : sp.closerThan(detector, 64);
            if (same) speakers.add(sp);
        }
        if (speakers.isEmpty()) return;
        float[] mono;
        float rate;
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(wav)))) {
            AudioFormat target = new AudioFormat(in.getFormat().getSampleRate(), 16, 1, true, false);
            AudioInputStream pcm = AudioSystem.getAudioInputStream(target, in);
            byte[] raw = pcm.readAllBytes();
            rate = target.getSampleRate();
            mono = new float[raw.length / 2];
            for (int i = 0; i < mono.length; i++) mono[i] = (short) ((raw[i * 2] & 255) | (raw[i * 2 + 1] << 8)) / 32768f;
        }
        AudioFormat out = new AudioFormat(rate, 16, 2, true, false);
        SourceDataLine line = AudioSystem.getSourceDataLine(out);
        line.open(out, (int) rate);
        line.start();
        int block = (int) (rate / 50); // 20 ms
        int maxDelay = (int) (rate * 0.25);
        int total = mono.length + maxDelay;
        byte[] buf = new byte[block * 4];
        Minecraft mc = Minecraft.getInstance();
        for (int off = 0; off < total; off += block) {
            float master = mc.options.getSoundSourceVolume(SoundSource.BLOCKS) * mc.options.getSoundSourceVolume(SoundSource.MASTER);
            var player = mc.player;
            if (player == null) break;
            var ear = player.getEyePosition();
            double yaw = Math.toRadians(player.getYRot());
            double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // vecteur "droite" du joueur
            int n = speakers.size();
            float[] gl = new float[n], gr = new float[n];
            int[] delay = new int[n];
            float sum = 0;
            for (int k = 0; k < n; k++) {
                BlockPos sp = speakers.get(k);
                double dx = sp.getX() + 0.5 - ear.x, dy = sp.getY() + 0.5 - ear.y, dz = sp.getZ() + 0.5 - ear.z;
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                float g = (float) Math.max(0, Math.min(1, 1.25 - d / 20.0));
                double len = Math.hypot(dx, dz);
                double pan = len < 0.5 ? 0 : (dx * rx + dz * rz) / len * 0.8;
                double angle = (pan + 1) * Math.PI / 4;
                gl[k] = g * (float) Math.cos(angle);
                gr[k] = g * (float) Math.sin(angle);
                delay[k] = (int) Math.min(maxDelay, d / 343.0 * rate);
                sum += g;
            }
            float norm = master / Math.max(1f, sum);
            int frames = Math.min(block, total - off);
            for (int i = 0; i < frames; i++) {
                float l = 0, r = 0;
                for (int k = 0; k < n; k++) {
                    int idx = off + i - delay[k];
                    if (idx < 0 || idx >= mono.length) continue;
                    l += mono[idx] * gl[k];
                    r += mono[idx] * gr[k];
                }
                short sl = (short) Math.max(-32767, Math.min(32767, l * norm * 32767));
                short sr = (short) Math.max(-32767, Math.min(32767, r * norm * 32767));
                buf[i * 4] = (byte) sl; buf[i * 4 + 1] = (byte) (sl >> 8);
                buf[i * 4 + 2] = (byte) sr; buf[i * 4 + 3] = (byte) (sr >> 8);
            }
            line.write(buf, 0, frames * 4);
        }
        line.drain();
        line.close();
    }

    private static void playAt(byte[] wav, float vol) throws Exception {
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(wav)))) {
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            if (vol <= 0.01f) {
                clip.close();
                return;
            }
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl g = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), (float) (20 * Math.log10(vol)))));
            }
            clip.start();
            Thread.sleep(clip.getMicrosecondLength() / 1000 + 150);
            clip.close();
        }
    }

    private Announcer() {
    }
}
