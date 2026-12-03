package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.mtr.rail.StraightRail;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.data.RailMath;
import org.mtr.core.generated.data.RailSchema;
import org.mtr.core.serializer.ReaderBase;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Rails "tout droit" : trace droit a la construction, puis raccord en douceur avec les rails colles a chaque bout,
 * recalcule a chaque fois que MTR met a jour les connexions entre rails (serveur et client).
 */
@Mixin(value = Rail.class, remap = false)
public abstract class RailMixin extends RailSchema implements StraightRail.RailAccess {

    @Shadow @Final public RailMath railMath;
    @Shadow @Final private boolean reversePositions;
    @Shadow @Final private ObjectOpenHashSet<Rail> connectedRails1;
    @Shadow @Final private ObjectOpenHashSet<Rail> connectedRails2;

    protected RailMixin(ReaderBase readerBase) {
        super(readerBase);
    }

    @Unique
    @Override
    public Position lapapeterie$position1() {
        return position1;
    }

    @Unique
    @Override
    public Position lapapeterie$position2() {
        return position2;
    }

    @Inject(method = "<init>*", at = @At("TAIL"))
    private void lapapeterie$straighten(CallbackInfo ci) {
        if (styles.contains(StraightRail.TAG)) {
            lapapeterie$applyPath(null, null);
        }
    }

    @Inject(method = "writeConnectedRailsCacheFromMap(Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;)V", at = @At("TAIL"))
    private void lapapeterie$adaptToNeighbours(Object2ObjectOpenHashMap<?, ?> positionsToRail, CallbackInfo ci) {
        if (styles.contains(StraightRail.TAG)) {
            double lineX = position2.getX() - position1.getX();
            double lineZ = position2.getZ() - position1.getZ();
            // Au noeud 1, le train arrive du voisin et part vers le noeud 2 ; au noeud 2, il part vers le voisin.
            double[] in1 = lapapeterie$bestNeighbour(connectedRails1, position1, lineX, lineZ);
            double[] in2 = lapapeterie$bestNeighbour(connectedRails2, position2, -lineX, -lineZ);
            lapapeterie$applyPath(in1, in2 == null ? null : new double[]{-in2[0], -in2[1]});
        }
    }

    /** Parmi les rails colles au noeud, celui qui prolonge le mieux la direction donnee (aiguillages). */
    @Unique
    private double[] lapapeterie$bestNeighbour(ObjectOpenHashSet<Rail> neighbours, Position node, double dirX, double dirZ) {
        double[] best = null;
        double bestDot = 0;
        double[] line = StraightRail.normalize(dirX, dirZ);
        if (line == null) {
            return null;
        }
        for (Rail neighbour : neighbours) {
            double[] exit = StraightRail.exitDirection(neighbour, node);
            if (exit != null) {
                double dot = exit[0] * line[0] + exit[1] * line[1];
                if (dot > bestDot) {
                    bestDot = dot;
                    best = exit;
                }
            }
        }
        return best;
    }

    /** Tangentes donnees dans le sens noeud 1 -> noeud 2 (null = suivre la ligne droite). */
    @Unique
    private void lapapeterie$applyPath(double[] tangentAt1, double[] tangentAt2) {
        // RailMath est construit dans l'ordre inverse quand reversePositions : on retourne tout.
        Position start = reversePositions ? position2 : position1;
        Position end = reversePositions ? position1 : position2;
        double[] tStart = reversePositions ? neg(tangentAt2) : tangentAt1;
        double[] tEnd = reversePositions ? neg(tangentAt1) : tangentAt2;
        ((StraightRail.PathTarget) railMath).lapapeterie$setPath(start, end,
                tStart == null ? Double.NaN : tStart[0], tStart == null ? Double.NaN : tStart[1],
                tEnd == null ? Double.NaN : tEnd[0], tEnd == null ? Double.NaN : tEnd[1],
                verticalRadius);
    }

    @Unique
    private static double[] neg(double[] v) {
        return v == null ? null : new double[]{-v[0], -v[1]};
    }

    /** Changer le style d'un rail droit (selecteur de styles MTR) ne doit pas le transformer en courbe. */
    @Inject(method = "copy(Lorg/mtr/core/data/Rail;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;)Lorg/mtr/core/data/Rail;", at = @At("HEAD"))
    private static void lapapeterie$keepStraight(Rail rail, ObjectArrayList<String> newStyles, CallbackInfoReturnable<Rail> cir) {
        if (StraightRail.isStraight(rail) && !newStyles.contains(StraightRail.TAG) && !newStyles.contains("lapapeterie_straight_off")) {
            newStyles.add(StraightRail.TAG);
        }
        newStyles.remove("lapapeterie_straight_off");
    }
}
