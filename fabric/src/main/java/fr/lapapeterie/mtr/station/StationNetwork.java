package fr.lapapeterie.mtr.station;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Paquets des annonces :
 *  - reglage d'un detecteur (client -> serveur, verifie : joueur proche) ;
 *  - "un train passe sur le detecteur" (client -> serveur, anti-repetition 20 s par detecteur) ;
 *  - annonce a jouer (serveur -> tous les joueurs de la dimension), diffusee par les haut-parleurs de la gare choisie.
 */
public final class StationNetwork {
    public static final ResourceLocation CONFIG = new ResourceLocation(LaPapeterieMTR.MOD_ID, "config");
    public static final ResourceLocation TRIGGER = new ResourceLocation(LaPapeterieMTR.MOD_ID, "trigger");
    public static final ResourceLocation ANNOUNCE = new ResourceLocation(LaPapeterieMTR.MOD_ID, "announce");

    public static final ResourceLocation LABEL = new ResourceLocation(LaPapeterieMTR.MOD_ID, "label");

    public static void register() {
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(LABEL, (server, p, h, buf, rs) -> {
            fr.lapapeterie.mtr.deco.LabelBlockEntity.Edit m = fr.lapapeterie.mtr.deco.LabelBlockEntity.Edit.decode(buf);
            server.execute(() -> m.handle(p));
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(CONFIG, (server, p, h, buf, rs) -> {
            Config m = Config.decode(buf);
            server.execute(() -> m.handle(p));
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(TRIGGER, (server, p, h, buf, rs) -> {
            Trigger m = Trigger.decode(buf);
            server.execute(() -> m.handle(p));
        });
    }

    public static FriendlyByteBuf buf() { return net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create(); }

    public record Config(BlockPos pos, String message, int jingle, String station, String voice) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeUtf(message, 300);
            buf.writeVarInt(jingle);
            buf.writeUtf(station, 100);
            buf.writeUtf(voice, 64);
        }

        public static Config decode(FriendlyByteBuf buf) {
            return new Config(buf.readBlockPos(), buf.readUtf(300), buf.readVarInt(), buf.readUtf(100), buf.readUtf(64));
        }

        void handle(ServerPlayer player) {
            {
                if (player == null || player.distanceToSqr(pos.getCenter()) > 64) return;
                if (player.level().getBlockEntity(pos) instanceof DetectorBlockEntity be) be.setConfig(message, jingle, station, voice);
            }
        }
    }

    public record Trigger(BlockPos pos) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
        }

        public static Trigger decode(FriendlyByteBuf buf) {
            return new Trigger(buf.readBlockPos());
        }

        void handle(ServerPlayer player) {
            {
                if (player == null || !player.level().isLoaded(pos)) return;
                if (!(player.level().getBlockEntity(pos) instanceof DetectorBlockEntity be)) return;
                long now = System.currentTimeMillis();
                if (now - be.lastAnnounce < 20_000) return;
                be.lastAnnounce = now;
                Announce a = new Announce(pos, be.getMessage(), be.getJingle(), be.getStation(), be.getVoice());
                FriendlyByteBuf b = buf();
                a.encode(b);
                for (ServerPlayer o : player.serverLevel().players()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(o, ANNOUNCE, new FriendlyByteBuf(b.copy()));
            }
        }
    }

    public record Announce(BlockPos detector, String message, int jingle, String station, String voice) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(detector);
            buf.writeUtf(message, 300);
            buf.writeVarInt(jingle);
            buf.writeUtf(station, 100);
            buf.writeUtf(voice, 64);
        }

        public static Announce decode(FriendlyByteBuf buf) {
            return new Announce(buf.readBlockPos(), buf.readUtf(300), buf.readVarInt(), buf.readUtf(100), buf.readUtf(64));
        }

    }

    private StationNetwork() {
    }
}
