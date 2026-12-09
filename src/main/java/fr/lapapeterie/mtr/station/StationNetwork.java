package fr.lapapeterie.mtr.station;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Paquets des annonces :
 *  - reglage d'un detecteur (client -> serveur, verifie : joueur proche) ;
 *  - "un train passe sur le detecteur" (client -> serveur, anti-repetition 20 s par detecteur) ;
 *  - annonce a jouer (serveur -> tous les joueurs de la dimension), diffusee par les haut-parleurs de la gare choisie.
 */
public final class StationNetwork {
    private static final String VERSION = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPapeterieMTR.MOD_ID, "annonces"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(0, Config.class, Config::encode, Config::decode, Config::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Trigger.class, Trigger::encode, Trigger::decode, Trigger::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, Announce.class, Announce::encode, Announce::decode, Announce::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, fr.lapapeterie.mtr.deco.LabelBlockEntity.Edit.class, fr.lapapeterie.mtr.deco.LabelBlockEntity.Edit::encode,
                fr.lapapeterie.mtr.deco.LabelBlockEntity.Edit::decode, (m, ctx) -> {
                    ctx.get().enqueueWork(() -> m.handle(ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public record Config(BlockPos pos, String message, int jingle, String station, String voice) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeUtf(message, 300);
            buf.writeVarInt(jingle);
            buf.writeUtf(station, 100);
            buf.writeUtf(voice, 64);
        }

        static Config decode(FriendlyByteBuf buf) {
            return new Config(buf.readBlockPos(), buf.readUtf(300), buf.readVarInt(), buf.readUtf(100), buf.readUtf(64));
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null || player.distanceToSqr(pos.getCenter()) > 64) return;
                if (player.level().getBlockEntity(pos) instanceof DetectorBlockEntity be) be.setConfig(message, jingle, station, voice);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record Trigger(BlockPos pos) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
        }

        static Trigger decode(FriendlyByteBuf buf) {
            return new Trigger(buf.readBlockPos());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null || !player.level().isLoaded(pos)) return;
                if (!(player.level().getBlockEntity(pos) instanceof DetectorBlockEntity be)) return;
                long now = System.currentTimeMillis();
                if (now - be.lastAnnounce < 20_000) return;
                be.lastAnnounce = now;
                CHANNEL.send(PacketDistributor.DIMENSION.with(() -> player.level().dimension()),
                        new Announce(pos, be.getMessage(), be.getJingle(), be.getStation(), be.getVoice()));
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record Announce(BlockPos detector, String message, int jingle, String station, String voice) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(detector);
            buf.writeUtf(message, 300);
            buf.writeVarInt(jingle);
            buf.writeUtf(station, 100);
            buf.writeUtf(voice, 64);
        }

        static Announce decode(FriendlyByteBuf buf) {
            return new Announce(buf.readBlockPos(), buf.readUtf(300), buf.readVarInt(), buf.readUtf(100), buf.readUtf(64));
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    fr.lapapeterie.mtr.client.station.Announcer.say(message, jingle, station, voice, detector)));
            ctx.get().setPacketHandled(true);
        }
    }

    private StationNetwork() {
    }
}
