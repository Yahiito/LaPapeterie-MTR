package fr.lapapeterie.mtr.client;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import fr.lapapeterie.mtr.item.RegleDeVoieItem;
import fr.lapapeterie.mtr.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LaPapeterieMTR.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        boolean ctrl = net.minecraft.client.gui.screens.Screen.hasControlDown();
        if (player != null && mc.screen == null && (player.isShiftKeyDown() || ctrl)
                && player.getMainHandItem().getItem() instanceof RegleDeVoieItem && event.getScrollDelta() != 0) {
            Network.CHANNEL.sendToServer(new Network.ScrollPacket(event.getScrollDelta() > 0 ? 1 : -1, ctrl));
            event.setCanceled(true);
        }
    }
}
