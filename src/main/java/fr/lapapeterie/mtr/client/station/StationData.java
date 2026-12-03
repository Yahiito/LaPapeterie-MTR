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
        public String clock() {
            return HHMM.format(Instant.ofEpochMilli(time));
        }
    }

    public static String stationName(BlockPos pos) {
        Station station = InitClient.findStation(new org.mtr.mapping.holder.BlockPos(pos));
        return station == null ? null : firstLanguage(station.getName());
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
