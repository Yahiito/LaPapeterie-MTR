package fr.lapapeterie.mtr.deco;

import fr.lapapeterie.mtr.station.StationNetwork;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.function.Supplier;

/** Ce qui differe entre Forge et Fabric pour les blocs de decor (version Forge). */
public final class DecoPlatform {
    private DecoPlatform() {
    }

    public static void client(Supplier<Runnable> r) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, r);
    }

    public static void sendLabel(LabelBlockEntity.Edit edit) {
        StationNetwork.CHANNEL.sendToServer(edit);
    }
}
