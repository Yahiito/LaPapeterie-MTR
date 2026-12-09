package fr.lapapeterie.mtr.client.deco;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.lapapeterie.mtr.deco.ClockBlock;
import fr.lapapeterie.mtr.deco.LabelBlock;
import fr.lapapeterie.mtr.deco.LabelBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/** Rendu des inscriptions modifiables et des aiguilles de l'horloge. Coordonnees en pixels de modele (0..16). */
public final class DecoRenderers {
    private DecoRenderers() {
    }

    /** Tourne la pose selon l'orientation du bloc (modele dessine face au nord). */
    private static void orient(PoseStack pose, BlockState state) {
        if (!state.hasProperty(HorizontalDirectionalBlock.FACING)) return;
        float y = (state.getValue(HorizontalDirectionalBlock.FACING).toYRot() + 180) % 360;
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-y));
        pose.translate(-0.5, 0, -0.5);
    }

    /**
     * Place la pose sur une face verticale : front = face nord (z) vue depuis le nord, sinon face sud vue depuis le sud.
     * (cx, cy) : centre en pixels, cx compte depuis la gauche du spectateur. Repere resultant : x vers la droite, y vers le haut, en pixels.
     */
    private static void onFace(PoseStack pose, boolean front, float z, float cx, float cy) {
        if (front) {
            pose.translate((16 - cx) / 16f, cy / 16f, z / 16f - 0.002f);
            pose.mulPose(Axis.YP.rotationDegrees(180));
        } else {
            pose.translate(cx / 16f, cy / 16f, z / 16f + 0.002f);
        }
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
    }

    // ------------------------------------------------------------------ inscriptions
    public static class Label implements BlockEntityRenderer<LabelBlockEntity> {
        private final Font font;

        public Label(BlockEntityRendererProvider.Context ctx) {
            font = ctx.getFont();
        }

        @Override
        public void render(LabelBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof LabelBlock block)) return;
            String text = be.getText();
            if (text.isEmpty()) return;
            pose.pushPose();
            orient(pose, be.getBlockState());
            switch (block.kind) {
                // panneau 12x12 px (x 2..14, y 10..22), "VOIE" imprime en haut
                case VOIE -> both(pose, buffers, text, 7, 9, 8, 14.6f, 5.2f, 9.5f, 0xFFF8F8F4, light);
                // panneau 12x12 px (x 2..14, y 2..14), "PORTES" en haut, fleche en bas
                case PORTE -> both(pose, buffers, text, 7, 9, 8, 7.9f, 3.4f, 10.5f, 0xFF141416, light);
                // panneau 14x12 px (x 1..15, y 2..14), fleche en haut
                case SORTIE -> both(pose, buffers, text, 7, 9, 8, 5.2f, 2.4f, 12f, 0xFFF8F8F4, light);
                // afficheur LED du comptoir (face avant z = 6), texte jaune lumineux
                case COMPTOIR -> draw(pose, buffers, text, true, 6, 12.25f, 10.1f, 3.0f, 3.6f, 0xFFFFD200, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }

        private void both(PoseStack pose, MultiBufferSource buffers, String text, float zFront, float zBack, float cx, float cy,
                          float height, float maxWidth, int color, int light) {
            draw(pose, buffers, text, true, zFront, cx, cy, height, maxWidth, color, light);
            draw(pose, buffers, text, false, zBack, cx, cy, height, maxWidth, color, light);
        }

        /** Texte centre en (cx, cy), hauteur des majuscules `height` px, largeur limitee a `maxWidth` px. */
        private void draw(PoseStack pose, MultiBufferSource buffers, String text, boolean front, float z, float cx, float cy,
                          float height, float maxWidth, int color, int light) {
            pose.pushPose();
            onFace(pose, front, z, cx, cy);
            int w = font.width(text);
            float s = Math.min(height / 7f, maxWidth / Math.max(1, w));
            pose.scale(s, -s, s);
            font.drawInBatch(text, -w / 2f, -3.5f, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ horloge
    public static class Clock implements BlockEntityRenderer<ClockBlock.Holder> {
        public Clock(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(ClockBlock.Holder be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (be.getLevel() == null) return;
            // Minecraft : tick 0 = 6 h, 1000 ticks par heure.
            double ticks = (be.getLevel().getDayTime() % 24000L) + 6000;
            double hours = (ticks / 1000.0) % 12;
            int minutes = (int) ((ticks % 1000) * 60 / 1000);          // aiguille des minutes par crans d'une minute
            double hourAngle = hours / 12 * Math.PI * 2;
            double minuteAngle = minutes / 60.0 * Math.PI * 2;
            pose.pushPose();
            orient(pose, be.getBlockState());
            for (boolean front : new boolean[]{true, false}) {
                pose.pushPose();
                onFace(pose, front, front ? 7 : 9, 8, 6);             // cadran : centre (8, 6) px, rayon ~4,2 px
                Matrix4f m = pose.last().pose();
                hand(buffers, m, hourAngle, 2.3f, 0.42f, 0xFF161618, light, 0.010f);
                hand(buffers, m, minuteAngle, 3.5f, 0.3f, 0xFF161618, light, 0.020f);
                hand(buffers, m, 0, 0.35f, 0.35f, 0xFF2A2A2A, light, 0.030f); // axe central
                pose.popPose();
            }
            pose.popPose();
        }

        /** Aiguille : rectangle de l'axe (-0,6 px) a `length`, angle compte dans le sens horaire depuis midi. */
        private static void hand(MultiBufferSource buffers, Matrix4f m, double angle, float length, float width, int argb, int light, float lift) {
            float dx = (float) Math.sin(angle), dy = (float) Math.cos(angle);
            float nx = dy * width / 2, ny = -dx * width / 2;
            float bx = -dx * 0.6f, by = -dy * 0.6f, tx = dx * length, ty = dy * length;
            float[][] q = {{bx - nx, by - ny}, {bx + nx, by + ny}, {tx + nx, ty + ny}, {tx - nx, ty - ny}};
            VertexConsumer vc = buffers.getBuffer(RenderType.textBackground());
            int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
            for (int k = 0; k < 4; k++) vc.vertex(m, q[k][0], q[k][1], lift).color(r, g, b, a).uv2(light).endVertex();
            for (int k = 3; k >= 0; k--) vc.vertex(m, q[k][0], q[k][1], lift).color(r, g, b, a).uv2(light).endVertex();
        }
    }
}
