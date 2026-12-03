package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.economie.money.CashHelper;
import fr.lapapeterie.economie.money.MoneyFormat;
import net.minecraft.client.Minecraft;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.mapper.ButtonWidgetExtension;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mod.generated.lang.TranslationProvider;
import org.mtr.mod.screen.TicketMachineScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ecran du distributeur de billets : prix en euros, boutons toujours actifs (le serveur verifie le paiement). */
@Mixin(value = TicketMachineScreen.class, remap = false)
public abstract class TicketMachineScreenMixin {

    @Shadow @Final private ButtonWidgetExtension[] buttons;

    @Inject(method = "tick2", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$enableButtons(CallbackInfo ci) {
        ci.cancel();
        for (ButtonWidgetExtension button : buttons) {
            button.setActiveMapped(true);
        }
    }

    /** "Emeraudes : N" -> "Especes : X EUR" */
    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lorg/mtr/mod/generated/lang/TranslationProvider$TranslationHolder;getMutableText([Ljava/lang/Object;)Lorg/mtr/mapping/holder/MutableText;",
            ordinal = 0))
    private MutableText lapapeterie$cashText(TranslationProvider.TranslationHolder holder, Object[] args) {
        long cash = Minecraft.getInstance().player == null ? 0 : CashHelper.countCash(Minecraft.getInstance().player);
        return TextHelper.translatable("lapapeterie_mtr.ticket.cash", MoneyFormat.format(cash));
    }

    /** "Ajouter N au solde pour M emeraudes" -> "Ajouter N au solde pour N EUR (carte ou especes)" */
    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lorg/mtr/mod/generated/lang/TranslationProvider$TranslationHolder;getMutableText([Ljava/lang/Object;)Lorg/mtr/mapping/holder/MutableText;",
            ordinal = 1))
    private MutableText lapapeterie$priceText(TranslationProvider.TranslationHolder holder, Object[] args) {
        int amount = (Integer) args[0];
        return TextHelper.translatable("lapapeterie_mtr.ticket.price", amount, MoneyFormat.format(amount * 100L));
    }
}
