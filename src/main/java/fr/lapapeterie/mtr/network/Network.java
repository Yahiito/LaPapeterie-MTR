package fr.lapapeterie.mtr.network;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import fr.lapapeterie.mtr.item.RegleDeVoieItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class Network {

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPapeterieMTR.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {
    }

    public static void register() {
        CHANNEL.messageBuilder(ScrollPacket.class, 0)
                .encoder(ScrollPacket::encode)
                .decoder(ScrollPacket::new)
                .consumerMainThread(ScrollPacket::handle)
                .add();
    }

    /** Accroupi + molette : rapport de pente ; Ctrl + molette : vitesse max. */
    public record ScrollPacket(int delta, boolean speed) {
        ScrollPacket(FriendlyByteBuf buf) {
            this(buf.readByte(), buf.readBoolean());
        }

        void encode(FriendlyByteBuf buf) {
            buf.writeByte(delta);
            buf.writeBoolean(speed);
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
                if (stack.getItem() instanceof RegleDeVoieItem) {
                    if (speed) {
                        RegleDeVoieItem.scrollSpeed(player, stack, delta);
                    } else {
                        RegleDeVoieItem.scrollRatio(player, stack, delta);
                    }
                }
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
