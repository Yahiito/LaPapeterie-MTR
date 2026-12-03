package fr.lapapeterie.mtr.client.station;

import fr.lapapeterie.mtr.station.DetectorBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Tick client du detecteur : chaque joueur calcule les annonces a partir des horaires MTR synchronises,
 * donc tout le monde entend la meme annonce au meme moment, sans paquet supplementaire.
 */
public final class DetectorClient {
    private static final Map<String, Long> DONE = new HashMap<>();

    public static void tick(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % 5 != 0) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64 * 64) return;
        int mode = state.getValue(DetectorBlock.MODE);
        String station = StationData.stationName(pos);
        long now = System.currentTimeMillis();
        DONE.values().removeIf(t -> t < now);
        for (StationData.Row r : StationData.platformRows(pos.above())) {
            if (!r.realtime()) continue;
            String voie = r.platform().isEmpty() ? "" : " voie " + r.platform();
            String train = r.line().isEmpty() ? "Le train" : "Le train " + r.line();
            // Arrivee : 30 s avant l'entree en gare
            long toArrival = r.atPlatform() ? -1 : r.secondsLeft();
            if (mode != 2 && !r.atPlatform() && toArrival <= 30 && toArrival > 20) {
                String text = r.terminating()
                        ? train + " en provenance de la ligne " + r.line() + " va entrer en gare" + voie + ". Ce train est terminus. "
                        + "Éloignez-vous de la bordure du quai, s'il vous plaît."
                        : train + " à destination de " + r.destination() + " va entrer en gare" + voie + ". "
                        + "Éloignez-vous de la bordure du quai, s'il vous plaît.";
                announce("in" + key(r), text, pos);
            }
            // Depart : 15 s avant
            if (mode != 1 && r.atPlatform() && !r.terminating()) {
                long toDeparture = (r.departure() - StationData.now()) / 1000;
                if (toDeparture <= 15 && toDeparture > 5) {
                    announce("out" + key(r), train + " à destination de " + r.destination() + " va partir" + voie
                            + ". Attention à la fermeture des portes.", pos);
                }
            }
        }
    }

    private static String key(StationData.Row r) {
        return r.line() + "|" + r.destination() + "|" + r.platform() + "|" + (r.time() / 10000);
    }

    private static void announce(String key, String text, BlockPos pos) {
        if (DONE.containsKey(key)) return;
        DONE.put(key, System.currentTimeMillis() + 120_000);
        Announcer.say(text, pos);
    }

    private DetectorClient() {
    }
}
