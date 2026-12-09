package fr.lapapeterie.mtr.mixin;

import org.mtr.mapping.holder.ClientPlayerEntity;
import org.mtr.mapping.holder.Text;
import org.mtr.mod.data.VehicleExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Masque la vitesse ecrite (« Speed: x m/s (y km/h) ») que MTR affiche dans la barre d'action pendant le trajet.
 * Seul le premier envoi de simulate() est vise ; les infos de station (second envoi) restent affichees.
 */
@Mixin(value = VehicleExtension.class, remap = false)
public abstract class VehicleExtensionMixin {
    @Redirect(method = "simulate", at = @At(value = "INVOKE",
            target = "Lorg/mtr/mapping/holder/ClientPlayerEntity;sendMessage(Lorg/mtr/mapping/holder/Text;Z)V", ordinal = 0))
    private void lapapeterie$hideSpeed(ClientPlayerEntity player, Text text, boolean actionBar) {
    }
}
