package fr.lapapeterie.mtr.client.station;

import net.minecraft.core.BlockPos;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Station;
import org.mtr.core.operation.ArrivalResponse;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongArrayList;
import org.mtr.mod.InitClient;
import org.mtr.mod.data.ArrivalsCacheClient;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Lecture des horaires MTR (donnees du serveur, identiques pour tous les joueurs). */
public final class StationData {
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH'h'mm").withZone(ZoneId.systemDefault());

    /** Un train affiche : heure, destination, ligne, voie, etat. */
    public record Row(long time, String destination, String line, int lineColor, String platform, long secondsLeft,
                      boolean atPlatform, boolean realtime, boolean terminating, long departure) {
        /** Heure du jeu a laquelle passe le train (comme le telephone). */
        public String clock() {
            return gameClock(Math.round((time - now()) * ticksPerMilli()), false);
        }
    }

    public static String stationName(BlockPos pos) {
        Station station = InitClient.findStation(new org.mtr.mapping.holder.BlockPos(pos));
        return station == null ? null : firstLanguage(station.getName());
    }

    /** Heure du jeu (jour Minecraft : 0 tick = 6h00), decalee de "ticksAhead" ticks. */
    public static String gameClock(long ticksAhead, boolean seconds) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        long t = (level == null ? 0 : level.getDayTime()) + Math.max(0, ticksAhead);
        long inDay = ((t % 24000) + 24000) % 24000;
        int h = (int) ((inDay / 1000 + 6) % 24), m = (int) (inDay % 1000 * 60 / 1000);
        if (!seconds) return String.format("%02dh%02d", h, m);
        int sec = (int) (inDay % 1000 * 3600 / 1000 % 60);
        return String.format("%02d:%02d:%02d", h, m, sec);
    }

    private static long sampleMs = -1, sampleTicks;
    private static double rate = 1 / 50.0;

    /** Vitesse reelle du jour (ticks par ms) : 1/50 en vanilla, autre chose avec TSO. Mesuree sur ~30 s. */
    public static double ticksPerMilli() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return rate;
        long ms = System.currentTimeMillis(), ticks = level.getDayTime(), dt = ticks - sampleTicks, dms = ms - sampleMs;
        if (sampleMs < 0 || dt < 0 || dms > 120_000 || dt > dms) { // debut, /time set ou pause : on repart
            sampleMs = ms;
            sampleTicks = ticks;
        } else if (dms >= 30_000) {
            rate = rate * 0.5 + dt / (double) dms * 0.5;
            sampleMs = ms;
            sampleTicks = ticks;
        }
        return rate;
    }

    public static long now() {
        return System.currentTimeMillis() + ArrivalsCacheClient.INSTANCE.getMillisOffset();
    }

    /** Trains de toute la gare qui contient le bloc. arrivals=false : departs (sans les terminus). */
    public static List<Row> rows(BlockPos pos, boolean arrivals) {
        List<Row> rows = new ArrayList<>();
        Station station = InitClient.findStation(new org.mtr.mapping.holder.BlockPos(pos));
        if (station == null) return rows;
        LongArrayList ids = new LongArrayList();
        station.savedRails.forEach(platform -> ids.add(((Platform) platform).getId()));
        collect(ids, arrivals, rows);
        return rows;
    }

    /** Trains du quai le plus proche (rayon 5). */
    public static List<Row> platformRows(BlockPos pos) {
        List<Row> rows = new ArrayList<>();
        LongArrayList ids = new LongArrayList();
        InitClient.findClosePlatform(new org.mtr.mapping.holder.BlockPos(pos), 5, platform -> ids.add(((Platform) platform).getId()));
        if (!ids.isEmpty()) collect(ids, true, rows);
        return rows;
    }

    private static void collect(LongArrayList ids, boolean arrivals, List<Row> rows) {
        long now = now();
        for (Object o : ArrivalsCacheClient.INSTANCE.requestArrivals(ids)) {
            ArrivalResponse a = (ArrivalResponse) o;
            if (!arrivals && a.getIsTerminating()) continue;
            long time = arrivals ? a.getArrival() : a.getDeparture();
            if (a.getDeparture() < now) continue;
            boolean atPlatform = a.getArrival() <= now;
            String line = a.getRouteNumber().isEmpty() ? firstLanguage(a.getRouteName()) : firstLanguage(a.getRouteNumber());
            rows.add(new Row(time, firstLanguage(a.getDestination()), line, a.getRouteColor(), firstLanguage(a.getPlatformName()),
                    (time - now) / 1000, atPlatform, a.getRealtime(), a.getIsTerminating(), a.getDeparture()));
        }
        rows.sort((x, y) -> Long.compare(x.time(), y.time()));
    }

    /** MTR separe les langues par "|" : on garde la premiere. */
    public static String firstLanguage(String s) {
        if (s == null) return "";
        int i = s.indexOf('|');
        return (i < 0 ? s : s.substring(0, i)).trim();
    }

    private StationData() {
    }
}
