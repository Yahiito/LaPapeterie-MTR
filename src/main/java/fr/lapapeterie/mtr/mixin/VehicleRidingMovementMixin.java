package fr.lapapeterie.mtr.mixin;

import org.mtr.mod.client.VehicleRidingMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep crouch available for walking inside a vehicle without treating it as the exit command. */
@Mixin(value = VehicleRidingMovement.class, remap = false)
public abstract class VehicleRidingMovementMixin {
    @Shadow private static float shiftHoldingTicks;

    @Inject(method = "tick()V", at = @At("TAIL"))
    private static void lapapeterie$disableDismountHold(CallbackInfo ci) {
        // MTR reads this counter to trigger its 30-tick dismount; zero it after its tick logic.
        shiftHoldingTicks = 0;
    }

    @Inject(method = "startRiding", at = @At("HEAD"))
    private static void lapapeterie$allowBoardingWhileSneaking(CallbackInfo ci) {
        shiftHoldingTicks = 0;
    }
}
