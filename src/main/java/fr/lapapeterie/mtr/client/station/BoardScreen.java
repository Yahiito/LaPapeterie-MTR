package fr.lapapeterie.mtr.client.station;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Ecran interactif (clic droit sur un ecran de gare) : agrandi, bascule Departs/Arrivees. */
public class BoardScreen extends Screen {
    private final BlockPos pos;
    private boolean arrivals;
    private final int kind;

    public static void open(BlockPos pos, boolean arrivals, int kind) {
        Minecraft.getInstance().setScreen(new BoardScreen(pos, arrivals, kind));
    }

    private BoardScreen(BlockPos pos, boolean arrivals, int kind) {
        super(Component.literal("Informations voyageurs"));
        this.pos = pos;
        this.arrivals = arrivals;
        this.kind = kind;
    }

    @Override
    protected void init() {
        if (kind == 2) return; // ecran de porte : rien a basculer
        int y = height / 2 + (int) (BoardRenderer.H * scale()) / 2 + 6;
        addRenderableWidget(Button.builder(Component.literal("Départs"), b -> arrivals = false).bounds(width / 2 - 104, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Arrivées"), b -> arrivals = true).bounds(width / 2 + 4, y, 100, 20).build());
    }

    private float scale() {
        return Math.min((width - 20f) / BoardRenderer.W, (height - 60f) / BoardRenderer.H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        float s = scale();
        g.pose().pushPose();
        g.pose().translate(width / 2f - BoardRenderer.W * s / 2, height / 2f - BoardRenderer.H * s / 2, 0);
        g.pose().scale(s, s, 1);
        g.pose().translate(0, 0, 10);
        BoardRenderer.draw(g.pose(), g.bufferSource(), font, pos, arrivals, kind, LightTexture.FULL_BRIGHT);
        g.flush();
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
