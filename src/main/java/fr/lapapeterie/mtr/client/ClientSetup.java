package fr.lapapeterie.mtr.client;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = LaPapeterieMTR.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(fr.lapapeterie.mtr.station.StationContent.BOARD_BE.get(), fr.lapapeterie.mtr.client.station.BoardRenderer::new);
        event.registerBlockEntityRenderer(fr.lapapeterie.mtr.station.StationContent.LABEL_BE.get(), fr.lapapeterie.mtr.client.deco.DecoRenderers.Label::new);
        event.registerBlockEntityRenderer(fr.lapapeterie.mtr.station.StationContent.CLOCK_BE.get(), fr.lapapeterie.mtr.client.deco.DecoRenderers.Clock::new);
        event.registerEntityRenderer(fr.lapapeterie.mtr.station.StationContent.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Meme indicateur que les connecteurs MTR : texture "selectionne" apres le premier clic sur un noeud.
        event.enqueueWork(() -> LaPapeterieMTR.RAIL_CONNECTORS.forEach(item -> ItemProperties.register(item.get(),
                new ResourceLocation("mtr", "selected"),
                (stack, level, entity, seed) -> stack.hasTag() && stack.getTag().contains("pos") ? 1 : 0)));
    }
}
