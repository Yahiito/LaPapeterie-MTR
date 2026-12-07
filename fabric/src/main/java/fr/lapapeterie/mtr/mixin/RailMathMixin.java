package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.mtr.rail.StraightRail;
import org.mtr.core.data.Position;
import org.mtr.core.data.RailMath;
import org.mtr.core.tool.Utilities;
import org.mtr.core.tool.Vector;
import org.mtr.libraries.it.unimi.dsi.fastutil.doubles.DoubleDoubleImmutablePair;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace libre pour RailMath : ligne droite de direction quelconque, ou courbe de Bezier cubique tangente aux
 * rails voisins. Le trace est echantillonne (abscisse curviligne) et remplace getPosition / getLength / render.
 */
@Mixin(value = RailMath.class, remap = false)
public abstract class RailMathMixin implements StraightRail.PathTarget {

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

    @Shadow
    private double getPositionY(double value) {
        throw new AssertionError();
    }

    /** Points du trace (centre des blocs deja ajoute) et abscisse curviligne cumulee ; null = trace MTR normal. */
    @Unique private double[] lapapeterie$xs;
    @Unique private double[] lapapeterie$zs;
    @Unique private double[] lapapeterie$cum;

    /** Trace MTR d origine, garde pour pouvoir le remettre quand plus aucun noeud incline n est voisin. */
    @Unique private double[] lapapeterie$original;
    @Unique private boolean[] lapapeterie$originalFlags;

    @Unique
    @Override
    public boolean lapapeterie$isCustom() {
        return lapapeterie$original != null;
    }

    @Unique
    @Override
    public void lapapeterie$restore() {
        final double[] o = lapapeterie$original;
        if (o == null) {
            return;
        }
        minX = (long) o[0]; minY = (long) o[1]; minZ = (long) o[2]; maxX = (long) o[3]; maxY = (long) o[4]; maxZ = (long) o[5];
        verticalRadius = o[6]; h1 = o[7]; k1 = o[8]; h2 = o[9]; k2 = o[10]; r1 = o[11]; r2 = o[12];
        tStart1 = o[13]; tEnd1 = o[14]; tStart2 = o[15]; tEnd2 = o[16];
        final boolean[] fl = lapapeterie$originalFlags;
        reverseT1 = fl[0]; reverseT2 = fl[1]; isStraight1 = fl[2]; isStraight2 = fl[3];
        lapapeterie$xs = null;
        lapapeterie$zs = null;
        lapapeterie$cum = null;
        lapapeterie$original = null;
    }

    @Unique
    @Override
    public void lapapeterie$setPath(Position start, Position end, double t0x, double t0z, double t1x, double t1z, double requestedVerticalRadius) {
        if (lapapeterie$original == null) {
            lapapeterie$original = new double[]{minX, minY, minZ, maxX, maxY, maxZ, verticalRadius, h1, k1, h2, k2, r1, r2,
                    tStart1, tEnd1, tStart2, tEnd2};
            lapapeterie$originalFlags = new boolean[]{reverseT1, reverseT2, isStraight1, isStraight2};
        }
        final double x1 = start.getX();
        final double z1 = start.getZ();
        final double x2 = end.getX();
        final double z2 = end.getZ();
        final double chord = Math.hypot(x2 - x1, z2 - z1);
        if (chord < 1.0E-4) {
            return;
        }
        final double h = (x2 - x1) / chord;
        final double k = (z2 - z1) / chord;

        // Segment droit "officiel" (formules de RailMath#getPositionXZ) : sert a isValid() et aux rails sans voisin.
        final double r;
        final double ts;
        final double te;
        if (Math.abs(h) >= 0.5 && Math.abs(k) >= 0.5) {
            r = (h * z1 - k * x1) / h / h;
            ts = x1 / h;
            te = x2 / h;
        } else {
            final double div = h * h - k * k;
            r = (h * z1 - k * x1) / div;
            ts = (h * x1 - k * z1) / div;
            te = (h * x2 - k * z2) / div;
        }
        h1 = h;
        k1 = k;
        r1 = r;
        tStart1 = ts;
        tEnd1 = te;
        reverseT1 = ts > te;
        isStraight1 = true;
        h2 = k2 = r2 = tStart2 = tEnd2 = 0;
        reverseT2 = false;
        isStraight2 = true;

        // Tangentes : NaN = direction de la ligne. Une tangente qui recule (> 90 degres) est ignoree.
        double ax = Double.isNaN(t0x) ? h : t0x;
        double az = Double.isNaN(t0x) ? k : t0z;
        double bx = Double.isNaN(t1x) ? h : t1x;
        double bz = Double.isNaN(t1x) ? k : t1z;
        if (ax * h + az * k <= 0.05) {
            ax = h;
            az = k;
        }
        if (bx * h + bz * k <= 0.05) {
            bx = h;
            bz = k;
        }
        final boolean curved = Math.abs(ax - h) + Math.abs(az - k) + Math.abs(bx - h) + Math.abs(bz - k) > 1.0E-6;

        if (curved) {
            final double c = chord / 3;
            final double p1x = x1 + ax * c;
            final double p1z = z1 + az * c;
            final double p2x = x2 - bx * c;
            final double p2z = z2 - bz * c;
            final int n = Math.max(32, (int) Math.ceil(chord * 8));
            final double[] xs = new double[n + 1];
            final double[] zs = new double[n + 1];
            final double[] cum = new double[n + 1];
            for (int i = 0; i <= n; i++) {
                final double t = (double) i / n;
                final double u = 1 - t;
                final double b0 = u * u * u;
                final double b1 = 3 * u * u * t;
                final double b2 = 3 * u * t * t;
                final double b3 = t * t * t;
                xs[i] = b0 * x1 + b1 * p1x + b2 * p2x + b3 * x2 + 0.5;
                zs[i] = b0 * z1 + b1 * p1z + b2 * p2z + b3 * z2 + 0.5;
                cum[i] = i == 0 ? 0 : cum[i - 1] + Math.hypot(xs[i] - xs[i - 1], zs[i] - zs[i - 1]);
            }
            lapapeterie$xs = xs;
            lapapeterie$zs = zs;
            lapapeterie$cum = cum;
        } else {
            lapapeterie$xs = null;
            lapapeterie$zs = null;
            lapapeterie$cum = null;
        }

        verticalRadius = Math.min(requestedVerticalRadius, getMaxVerticalRadius());

        final double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        render((qx, qz, wx, wz, ex, ez, rx, rz, y1, y2) -> {
            b[0] = Math.min(b[0], Math.min(Math.min(qx, wx), Math.min(ex, rx)));
            b[1] = Math.min(b[1], Math.min(y1, y2));
            b[2] = Math.min(b[2], Math.min(Math.min(qz, wz), Math.min(ez, rz)));
            b[3] = Math.max(b[3], Math.max(Math.max(qx, wx), Math.max(ex, rx)));
            b[4] = Math.max(b[4], Math.max(y1, y2));
            b[5] = Math.max(b[5], Math.max(Math.max(qz, wz), Math.max(ez, rz)));
        }, 0.1, 0, 0);
        minX = b[0] > b[3] ? 0 : (long) Math.floor(b[0]);
        minY = b[1] > b[4] ? 0 : (long) Math.floor(b[1]);
        minZ = b[2] > b[5] ? 0 : (long) Math.floor(b[2]);
        maxX = b[3] < b[0] ? 0 : (long) Math.ceil(b[3]);
        maxY = b[4] < b[1] ? 0 : (long) Math.ceil(b[4]);
        maxZ = b[5] < b[2] ? 0 : (long) Math.ceil(b[5]);
    }

    /** Point du trace a l'abscisse s : {x, z, dirX, dirZ}. */
    @Unique
    private double[] lapapeterie$sample(double s) {
        final double[] cum = lapapeterie$cum;
        final int last = cum.length - 1;
        int lo = 0;
        int hi = last;
        while (hi - lo > 1) {
            final int mid = (lo + hi) >>> 1;
            if (cum[mid] <= s) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        final double seg = cum[hi] - cum[lo];
        final double f = seg < 1.0E-12 ? 0 : Utilities.clamp((s - cum[lo]) / seg, 0, 1);
        final double dx = lapapeterie$xs[hi] - lapapeterie$xs[lo];
        final double dz = lapapeterie$zs[hi] - lapapeterie$zs[lo];
        final double dl = Math.hypot(dx, dz);
        return new double[]{
                lapapeterie$xs[lo] + dx * f,
                lapapeterie$zs[lo] + dz * f,
                dl < 1.0E-12 ? 1 : dx / dl,
                dl < 1.0E-12 ? 0 : dz / dl};
    }

    @Inject(method = "getLength", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$getLength(CallbackInfoReturnable<Double> cir) {
        if (lapapeterie$cum != null) {
            cir.setReturnValue(lapapeterie$cum[lapapeterie$cum.length - 1]);
        }
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$getPosition(double rawValue, boolean reverse, CallbackInfoReturnable<Vector> cir) {
        if (lapapeterie$cum != null) {
            final double length = lapapeterie$cum[lapapeterie$cum.length - 1];
            final double clamped = Utilities.clamp(rawValue, 0, length);
            final double value = reverse ? length - clamped : clamped;
            final double[] p = lapapeterie$sample(value);
            cir.setReturnValue(new Vector(p[0], getPositionY(value), p[1]));
        }
    }

    @Inject(method = "getHorizontalRadii", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$getHorizontalRadii(CallbackInfoReturnable<DoubleDoubleImmutablePair> cir) {
        if (lapapeterie$cum != null) {
            cir.setReturnValue(new DoubleDoubleImmutablePair(0, 0));
        }
    }

    /** Meme decoupage que RailMath#renderSegment, sur le trace echantillonne. */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$render(RailMath.RenderRail callback, double interval, float offsetRadius1, float offsetRadius2, CallbackInfo ci) {
        if (lapapeterie$cum == null) {
            return;
        }
        ci.cancel();
        final double count = lapapeterie$cum[lapapeterie$cum.length - 1];
        final double increment = count >= 0.5 && interval > 0 ? count / Math.round(count) * interval : 0.5;
        double pc1x = 0, pc1z = 0, pc2x = 0, pc2z = 0, previousY = 0;
        boolean first = true;
        for (double i = 0; i < count + increment - 0.1; i += increment) {
            final double s = Math.min(i, count);
            final double[] p = lapapeterie$sample(s);
            // Decalage lateral : meme sens que les segments droits de MTR, vecteur (dirZ, -dirX).
            final double c1x = p[0] + p[3] * offsetRadius2;
            final double c1z = p[1] - p[2] * offsetRadius2;
            final double c2x = p[0] + p[3] * offsetRadius1;
            final double c2z = p[1] - p[2] * offsetRadius1;
            final double y = getPositionY(s);
            if (!first) {
                callback.renderRail(pc1x, pc1z, pc2x, pc2z, c1x, c1z, c2x, c2z, previousY, y);
            }
            first = false;
            pc1x = c2x;
            pc1z = c2z;
            pc2x = c1x;
            pc2z = c1z;
            previousY = y;
        }
    }
}
