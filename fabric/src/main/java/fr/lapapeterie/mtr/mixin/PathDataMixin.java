package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.mtr.rail.StraightRail;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Rail;
import org.mtr.core.generated.data.PathDataSchema;
import org.mtr.core.serializer.ReaderBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Un trajet recu du serveur n'a pas de rail : MTR en recree un par defaut (courbe d'origine) a chaque appel.
 * On rend le vrai rail du monde quand il existe, pour que les trains suivent les traces inclines / droits.
 */
@Mixin(value = PathData.class, remap = false)
public abstract class PathDataMixin extends PathDataSchema {

    @Shadow private Rail rail;

    protected PathDataMixin(ReaderBase readerBase) {
        super(readerBase);
    }

    @Inject(method = "getRail", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$realRail(CallbackInfoReturnable<Rail> cir) {
        if (rail == null) {
            final Rail real = StraightRail.RAILS.get(StraightRail.key(startPosition, endPosition));
            if (real != null) {
                cir.setReturnValue(real);
            }
        }
    }
}
