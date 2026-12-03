package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.mtr.rail.StraightRail;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.data.RailMath;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Ajoute a RailMath un mode "ligne droite" de direction quelconque.
 * Reutilise la representation des segments droits de MTR (h = cos, k = sin, r = decalage, t = abscisse),
 * dont les formules sont valables pour n'importe quel angle, pas seulement les 16 directions.
 */
@Mixin(value = RailMath.class, remap = false)
public abstract class RailMathMixin implements StraightRail.Straightenable {

    @Shadow @Final @Mutable public long minX;
    @Shadow @Final @Mutable public long minY;
    @Shadow @Final @Mutable public long minZ;
    @Shadow @Final @Mutable public long maxX;
    @Shadow @Final @Mutable public long maxY;
    @Shadow @Final @Mutable public long maxZ;
    @Shadow @Final @Mutable private double verticalRadius;
    @Shadow @Final @Mutable private double h1;
    @Shadow @Final @Mutable private double k1;
    @Shadow @Final @Mutable private double h2;
    @Shadow @Final @Mutable private double k2;
    @Shadow @Final @Mutable private double r1;
    @Shadow @Final @Mutable private double r2;
    @Shadow @Final @Mutable private double tStart1;
    @Shadow @Final @Mutable private double tEnd1;
    @Shadow @Final @Mutable private double tStart2;
    @Shadow @Final @Mutable private double tEnd2;
    @Shadow @Final @Mutable private boolean reverseT1;
    @Shadow @Final @Mutable private boolean reverseT2;
    @Shadow @Final @Mutable private boolean isStraight1;
    @Shadow @Final @Mutable private boolean isStraight2;

    @Shadow
    public abstract double getMaxVerticalRadius();

    @Shadow
    public abstract void render(RailMath.RenderRail callback, double interval, float offsetRadius1, float offsetRadius2);

    @Unique
    @Override
    public void lapapeterie$straighten(Position start, Position end, double requestedVerticalRadius) {
        final double x1 = start.getX();
        final double z1 = start.getZ();
        final double x2 = end.getX();
        final double z2 = end.getZ();
        final double length = Math.hypot(x2 - x1, z2 - z1);
        if (length < 1.0E-4) {
            return;
        }
        final double h = (x2 - x1) / length;
        final double k = (z2 - z1) / length;

        // Memes formules que MTR pour ses segments droits (voir RailMath#getPositionXZ).
        final double r;
        final double tStart;
        final double tEnd;
        if (Math.abs(h) >= 0.5 && Math.abs(k) >= 0.5) {
            r = (h * z1 - k * x1) / h / h;
            tStart = x1 / h;
            tEnd = x2 / h;
        } else {
            final double div = h * h - k * k; // cos(2 * angle), jamais nul ici
            r = (h * z1 - k * x1) / div;
            tStart = (h * x1 - k * z1) / div;
            tEnd = (h * x2 - k * z2) / div;
        }

        h1 = h;
        k1 = k;
        r1 = r;
        tStart1 = tStart;
        tEnd1 = tEnd;
        reverseT1 = tStart > tEnd;
        isStraight1 = true;
        h2 = k2 = r2 = tStart2 = tEnd2 = 0;
        reverseT2 = false;
        isStraight2 = true;

        verticalRadius = Math.min(requestedVerticalRadius, getMaxVerticalRadius());

        // Recalcul de la boite englobante (comme le constructeur de RailMath).
        final double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        render((ax, az, bx, bz, cx, cz, dx, dz, y1, y2) -> {
            b[0] = Math.min(b[0], Math.min(Math.min(ax, bx), Math.min(cx, dx)));
            b[1] = Math.min(b[1], Math.min(y1, y2));
            b[2] = Math.min(b[2], Math.min(Math.min(az, bz), Math.min(cz, dz)));
            b[3] = Math.max(b[3], Math.max(Math.max(ax, bx), Math.max(cx, dx)));
            b[4] = Math.max(b[4], Math.max(y1, y2));
            b[5] = Math.max(b[5], Math.max(Math.max(az, bz), Math.max(cz, dz)));
        }, 0.1, 0, 0);
        minX = b[0] > b[3] ? 0 : (long) Math.floor(b[0]);
        minY = b[1] > b[4] ? 0 : (long) Math.floor(b[1]);
        minZ = b[2] > b[5] ? 0 : (long) Math.floor(b[2]);
        maxX = b[3] < b[0] ? 0 : (long) Math.ceil(b[3]);
        maxY = b[4] < b[1] ? 0 : (long) Math.ceil(b[4]);
        maxZ = b[5] < b[2] ? 0 : (long) Math.ceil(b[5]);
    }
}
