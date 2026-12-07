package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.mtr.rail.StraightRail;
import org.mtr.core.data.Rail;
import org.mtr.core.operation.UpdateDataRequest;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.Screen;
import org.mtr.mapping.mapper.ButtonWidgetExtension;
import org.mtr.mapping.mapper.ScreenExtension;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mod.InitClient;
import org.mtr.mod.client.IDrawing;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.packet.PacketUpdateData;
import org.mtr.mod.screen.RailModifierScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu du Pinceau MTR sur un rail : boutons "Tout droit : Oui / Non" et "Inclinaison : N:1". */
@Mixin(value = RailModifierScreen.class, remap = false)
public abstract class RailModifierScreenMixin {

    @Shadow @Final private Rail rail;
    @Shadow @Final private int xStart;
    @Shadow @Final private int buttonsWidth;

    @Inject(method = "init2", at = @At("TAIL"))
    private void lapapeterie$addStraightButton(CallbackInfo ci) {
        if (rail == null) {
            return;
        }
        boolean straight = StraightRail.isStraight(rail);
        ButtonWidgetExtension button = new ButtonWidgetExtension(0, 0, 0, 20,
                TextHelper.translatable(straight ? "lapapeterie_mtr.straight.on" : "lapapeterie_mtr.straight.off"),
                b -> {
                    ObjectArrayList<String> styles = new ObjectArrayList<>(rail.getStyles());
                    styles.remove(StraightRail.TAG);
                    if (!straight) {
                        styles.removeIf(style -> style.startsWith(StraightRail.SLOPE_PREFIX));
                        styles.add(StraightRail.SLOPE_OFF);
                    }
                    // "_off" empeche Rail.copy de remettre le marqueur (voir RailMixin), puis est retire.
                    styles.add(straight ? "lapapeterie_straight_off" : StraightRail.TAG);
                    InitClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateData(
                            new UpdateDataRequest(MinecraftClientData.getInstance()).addRail(Rail.copy(rail, styles))));
                    MinecraftClient.getInstance().openScreen((Screen) null);
                });
        IDrawing.setPositionAndWidth(button, xStart + buttonsWidth + 6, 0, 110);
        ((ScreenExtension) (Object) this).addChild(new ClickableWidget(button));

        // Inclinaison : chaque clic passe au choix suivant et l applique tout de suite (le menu reste ouvert).
        final int[] current = {StraightRail.slopeOf(rail)};
        final ButtonWidgetExtension[] slopeButton = new ButtonWidgetExtension[1];
        slopeButton[0] = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("Inclinaison : " + StraightRail.slopeLabel(current[0])), b -> {
            int index = 0;
            for (int i = 0; i < StraightRail.SLOPES.length; i++) {
                if (StraightRail.SLOPES[i] == current[0]) {
                    index = i;
                }
            }
            current[0] = StraightRail.SLOPES[(index + 1) % StraightRail.SLOPES.length];
            ObjectArrayList<String> styles = new ObjectArrayList<>(rail.getStyles());
            styles.removeIf(style -> style.startsWith(StraightRail.SLOPE_PREFIX));
            if (current[0] >= 0) {
                styles.remove(StraightRail.TAG);
                styles.add("lapapeterie_straight_off");
                styles.add(StraightRail.SLOPE_PREFIX + current[0]);
            } else {
                styles.add(StraightRail.SLOPE_OFF);
            }
            InitClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateData(
                    new UpdateDataRequest(MinecraftClientData.getInstance()).addRail(Rail.copy(rail, styles))));
            ((net.minecraft.client.gui.components.AbstractWidget) (Object) slopeButton[0]).setMessage(TextHelper.literal("Inclinaison : " + StraightRail.slopeLabel(current[0])).data);
        });
        IDrawing.setPositionAndWidth(slopeButton[0], xStart + buttonsWidth + 6, 22, 110);
        ((ScreenExtension) (Object) this).addChild(new ClickableWidget(slopeButton[0]));
    }
}
