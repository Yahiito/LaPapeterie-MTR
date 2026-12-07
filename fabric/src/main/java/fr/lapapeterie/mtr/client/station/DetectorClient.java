package fr.lapapeterie.mtr.client.station;

import fr.lapapeterie.mtr.station.StationNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.mtr.core.data.Vehicle;
import org.mtr.core.tool.Vector;
import org.mtr.mod.client.MinecraftClientData;

import java.util.HashMap;
import java.util.Map;

/**
 * Comme l'annonceur MTR : le client voit la tete du train passer au-dessus du detecteur et previent le serveur,
 * qui renvoie l'annonce a tout le monde (une seule fois grace a l'anti-repetition du serveur).
 */
public final class DetectorClient {
    private static final Map<BlockPos, Long> SENT = new HashMap<>();

    public static void tick(Level level, BlockPos pos) {
        double cx = pos.getX() + 0.5, cz = pos.getZ() + 0.5;
        for (Object o : MinecraftClientData.getInstance().vehicles) {
            Vector head = ((Vehicle) o).getHeadPosition();
            if (head == null) continue;
            double dy = head.y - pos.getY();
            if (Math.abs(head.x - cx) <= 1.5 && Math.abs(head.z - cz) <= 1.5 && dy >= 0 && dy <= 4) {
                long now = System.currentTimeMillis();
                Long last = SENT.get(pos);
                if (last == null || now - last > 20_000) {
                    SENT.put(pos.immutable(), now);
                    fr.lapapeterie.mtr.client.StationClient.trigger(new StationNetwork.Trigger(pos));
                }
                return;
            }
        }
    }

    private DetectorClient() {
    }
}
