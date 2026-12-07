package fr.lapapeterie.mtr.client;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

public final class ClientSetup implements net.fabricmc.api.ClientModInitializer {


    @Override
    public void onInitializeClient() {
        StationClient.register();
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(fr.lapapeterie.mtr.station.StationContent.BOARD_BE.get(), fr.lapapeterie.mtr.client.station.BoardRenderer::new);
        // Meme indicateur que les connecteurs MTR : texture "selectionne" apres le premier clic sur un noeud.
        LaPapeterieMTR.RAIL_CONNECTORS.forEach(item -> ItemProperties.register(item.get(),
                new ResourceLocation("mtr", "selected"),
                (stack, level, entity, seed) -> stack.hasTag() && stack.getTag().contains("pos") ? 1 : 0));
    }
}
