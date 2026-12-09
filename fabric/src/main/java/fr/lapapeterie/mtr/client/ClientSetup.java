package fr.lapapeterie.mtr.client;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

public final class ClientSetup implements net.fabricmc.api.ClientModInitializer {


    @Override
    public void onInitializeClient() {
        StationClient.register();
        // Fabric ignore "render_type" des modeles : couche cutout pour les blocs a pixels transparents.
        fr.lapapeterie.mtr.block.ModBlocks.cutout().forEach(b -> net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE
                .putBlock(b.get(), net.minecraft.client.renderer.RenderType.cutout()));
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(fr.lapapeterie.mtr.station.StationContent.BOARD_BE.get(), fr.lapapeterie.mtr.client.station.BoardRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(fr.lapapeterie.mtr.station.StationContent.LABEL_BE.get(), fr.lapapeterie.mtr.client.deco.DecoRenderers.Label::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(fr.lapapeterie.mtr.station.StationContent.CLOCK_BE.get(), fr.lapapeterie.mtr.client.deco.DecoRenderers.Clock::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(fr.lapapeterie.mtr.station.StationContent.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        // Meme indicateur que les connecteurs MTR : texture "selectionne" apres le premier clic sur un noeud.
        LaPapeterieMTR.RAIL_CONNECTORS.forEach(item -> ItemProperties.register(item.get(),
                new ResourceLocation("mtr", "selected"),
                (stack, level, entity, seed) -> stack.hasTag() && stack.getTag().contains("pos") ? 1 : 0));
    }
}
