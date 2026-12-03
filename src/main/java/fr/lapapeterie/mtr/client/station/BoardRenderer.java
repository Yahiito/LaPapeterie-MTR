package fr.lapapeterie.mtr.client.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.lapapeterie.mtr.station.BoardBlock;
import fr.lapapeterie.mtr.station.BoardBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix4f;

import java.util.List;

/** Dessine l'ecran : 3 blocs de large sur 1,75 de haut, centre sur le bloc, colle au mur. */
public class BoardRenderer implements BlockEntityRenderer<BoardBlockEntity> {
    public static final int W = 240, H = 140, ROWS = 8, ROW_H = 14, HEADER = 18;
    public static final int BLUE = 0xFF0B2A6F, BLUE2 = 0xFF0E3283, GREEN = 0xFF156B35, GREEN2 = 0xFF1A7D3F,
            YELLOW = 0xFFFFD200, WHITE = 0xFFFFFFFF;

    public BoardRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BoardBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof BoardBlock block)) return;
        var facing = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        // Repere local : la face avant regarde +z ; la plaque (2 px) est collee au mur en z = -0.5.
        pose.translate(0, 0.375 + 1.75 / 2, -0.5 + 2 / 16f + 0.01);
        float scale = 3f / W;
        pose.scale(scale, -scale, scale);
        pose.translate(-W / 2f, 0, 0);
        draw(pose, buffers, Minecraft.getInstance().font, be.getBlockPos(), block.arrivals, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** Dessin commun (monde et ecran detaille). */
    public static void draw(PoseStack pose, MultiBufferSource buffers, Font font, net.minecraft.core.BlockPos pos, boolean arrivals, int light) {
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackground());
        int base = arrivals ? GREEN : BLUE, alt = arrivals ? GREEN2 : BLUE2;
        rect(vc, m, -4, -4, W + 4, H + 4, 0xFF202226, light, -0.6f);       // cadre
        rect(vc, m, 0, 0, W, H, base, light, -0.4f);
        String station = StationData.stationName(pos);
        List<StationData.Row> rows = station == null ? List.of() : StationData.rows(pos, arrivals);
        long blink = System.currentTimeMillis() / 600 % 2;
        for (int i = 0; i < ROWS; i++) {
            int y = HEADER + i * ROW_H;
            if (i % 2 == 1) rect(vc, m, 0, y, W, y + ROW_H, alt, light, -0.2f);
        }
        text(font, pose, buffers, arrivals ? "Arrivées" : "Départs", 4, 5, YELLOW, light, 1.2f);
        String clock = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
        text(font, pose, buffers, clock, W - 4 - font.width(clock), 5, WHITE, light, 1f);
        if (station != null) text(font, pose, buffers, cut(font, station, 110), 72, 5, 0xFFB8C8F0, light, 1f);
        if (station == null) {
            text(font, pose, buffers, "Écran hors d'une gare MTR", 8, HEADER + 6, WHITE, light, 1f);
        } else if (rows.isEmpty()) {
            text(font, pose, buffers, "Aucun train prévu", 8, HEADER + 6, WHITE, light, 1f);
        }
        for (int i = 0; i < Math.min(ROWS, rows.size()); i++) {
            StationData.Row r = rows.get(i);
            int y = HEADER + i * ROW_H + 3;
            text(font, pose, buffers, r.clock(), 4, y, YELLOW, light, 1f);
            rect(vc, m, 38, y - 1, 41, y + 9, 0xFF000000 | r.lineColor(), light, -0.1f);
            text(font, pose, buffers, cut(font, r.line(), 40), 44, y, WHITE, light, 1f);
            text(font, pose, buffers, cut(font, r.destination(), 100), 88, y, WHITE, light, 1f);
            String state = state(r, arrivals);
            if (!state.isEmpty() && (r.secondsLeft() > 60 || blink == 0)) text(font, pose, buffers, state, 192 - font.width(state), y, YELLOW, light, 1f);
            rect(vc, m, W - 20, y - 2, W - 3, y + 10, WHITE, light, -0.1f);
            String voie = cut(font, r.platform(), 16);
            text(font, pose, buffers, voie, W - 11.5f - font.width(voie) / 2f, y, base, light, 1f);
        }
    }

    public static String state(StationData.Row r, boolean arrivals) {
        if (r.atPlatform()) return "à quai";
        if (r.secondsLeft() <= 60) return arrivals ? "arrive" : "imminent";
        if (!r.realtime()) return "";
        return r.secondsLeft() < 3600 ? (r.secondsLeft() / 60) + " min" : "";
    }

    private static String cut(Font font, String s, int width) {
        return font.width(s) <= width ? s : font.plainSubstrByWidth(s, width - font.width("…")) + "…";
    }

    private static void rect(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int argb, int light, float back) {
        int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        vc.vertex(m, x0, y0, back).color(r, g, b, a).uv2(light).endVertex();
        vc.vertex(m, x0, y1, back).color(r, g, b, a).uv2(light).endVertex();
        vc.vertex(m, x1, y1, back).color(r, g, b, a).uv2(light).endVertex();
        vc.vertex(m, x1, y0, back).color(r, g, b, a).uv2(light).endVertex();
    }

    private static void text(Font font, PoseStack pose, MultiBufferSource buffers, String s, float x, float y, int color, int light, float size) {
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(size, size, 1);
        font.drawInBatch(s, 0, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(BoardBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
