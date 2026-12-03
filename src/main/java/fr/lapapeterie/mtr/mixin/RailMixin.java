package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.mtr.rail.StraightRail;
import org.mtr.core.data.Rail;
import org.mtr.core.data.RailMath;
import org.mtr.core.generated.data.RailSchema;
import org.mtr.core.serializer.ReaderBase;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apres la construction d'un rail MTR (pose, chargement de la sauvegarde, synchronisation client),
 * redresse son trace si le rail porte le marqueur {@link StraightRail#TAG}.
 */
@Mixin(value = Rail.class, remap = false)
public abstract class RailMixin extends RailSchema {

    @Shadow @Final public RailMath railMath;
    @Shadow @Final private boolean reversePositions;

    protected RailMixin(ReaderBase readerBase) {
        super(readerBase);
    }

    @Inject(method = "<init>*", at = @At("TAIL"))
    private void lapapeterie$straighten(CallbackInfo ci) {
        if (styles.contains(StraightRail.TAG)) {
            ((StraightRail.Straightenable) railMath).lapapeterie$straighten(
                    reversePositions ? position2 : position1,
                    reversePositions ? position1 : position2,
                    verticalRadius);
        }
    }

    /** Changer le style d'un rail droit (selecteur de styles MTR) ne doit pas le transformer en courbe. */
    @Inject(method = "copy(Lorg/mtr/core/data/Rail;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;)Lorg/mtr/core/data/Rail;", at = @At("HEAD"))
    private static void lapapeterie$keepStraight(Rail rail, ObjectArrayList<String> newStyles, CallbackInfoReturnable<Rail> cir) {
        if (StraightRail.isStraight(rail) && !newStyles.contains(StraightRail.TAG)) {
            newStyles.add(StraightRail.TAG);
        }
    }
}
