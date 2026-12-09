package fr.lapapeterie.mtr.client;

import fr.lapapeterie.mtr.station.StationNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Réception des annonces et envoi des paquets client vers serveur. */
public final class StationClient {
    private StationClient() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(StationNetwork.ANNOUNCE, (mc, h, buf, rs) -> {
            var a = StationNetwork.Announce.decode(buf);
            mc.execute(() -> fr.lapapeterie.mtr.client.station.Announcer.say(a.message(), a.jingle(), a.station(), a.voice(), a.detector()));
        });
    }

    public static void config(StationNetwork.Config c) {
        var b = StationNetwork.buf();
        c.encode(b);
        ClientPlayNetworking.send(StationNetwork.CONFIG, b);
    }

    public static void label(fr.lapapeterie.mtr.deco.LabelBlockEntity.Edit e) {
        var b = StationNetwork.buf();
        e.encode(b);
        ClientPlayNetworking.send(StationNetwork.LABEL, b);
    }

    public static void trigger(StationNetwork.Trigger t) {
        var b = StationNetwork.buf();
        t.encode(b);
        ClientPlayNetworking.send(StationNetwork.TRIGGER, b);
    }
}
