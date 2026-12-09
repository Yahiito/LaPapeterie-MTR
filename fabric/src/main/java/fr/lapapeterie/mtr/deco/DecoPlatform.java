package fr.lapapeterie.mtr.deco;

import java.util.function.Supplier;

/** Ce qui differe entre Forge et Fabric pour les blocs de decor (version Fabric). */
public final class DecoPlatform {
    private DecoPlatform() {
    }

    public static void client(Supplier<Runnable> r) {
        fr.lapapeterie.mtr.Plat.client(r);
    }

    public static void sendLabel(LabelBlockEntity.Edit edit) {
        fr.lapapeterie.mtr.client.StationClient.label(edit);
    }
}
