package fr.lapapeterie.mtr.client.deco;

import fr.lapapeterie.mtr.deco.DecoPlatform;
import fr.lapapeterie.mtr.deco.LabelBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Saisie du texte d'un panneau / comptoir (clic droit avec le Pinceau MTR). */
public class LabelScreen extends Screen {
    private final BlockPos pos;
    private final String initial;
    private final int maxLength;
    private EditBox box;

    public static void open(BlockPos pos, String text, int maxLength) {
        Minecraft.getInstance().setScreen(new LabelScreen(pos, text, maxLength));
    }

    private LabelScreen(BlockPos pos, String text, int maxLength) {
        super(Component.literal("Inscription"));
        this.pos = pos;
        this.initial = text;
        this.maxLength = maxLength;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 10;
        box = new EditBox(font, x, y, 200, 20, Component.literal("Texte"));
        box.setMaxLength(maxLength);
        box.setValue(initial);
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("Enregistrer"), b -> save()).bounds(x, y + 28, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> onClose()).bounds(x + 105, y + 28, 95, 20).build());
        setInitialFocus(box);
    }

    private void save() {
        DecoPlatform.sendLabel(new LabelBlockEntity.Edit(pos, box.getValue()));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 || key == 335) { // Entree
            save();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xFFFFFF);
        g.drawCenteredString(font, "Lettre ou numéro affiché (" + maxLength + " caractères max.)", width / 2, height / 2 - 26, 0xA0A0A0);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
