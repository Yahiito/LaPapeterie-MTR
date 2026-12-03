package fr.lapapeterie.mtr.rail;

import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;

/**
 * Voie droite a pente exacte.
 * <p>
 * MTR ne connait que 16 directions de noeud (tous les 22,5 degres) : un rail entre deux noeuds
 * paralleles decales sur le cote devient une courbe en S. Les rails marques avec {@link #TAG}
 * dans leurs styles sont recalcules en ligne droite parfaite entre les deux noeuds
 * (3:1, 4:1, 5:1... ou n'importe quel decalage).
 */
public final class StraightRail {

    /** Marqueur stocke dans la liste des styles du rail (sauvegarde et synchronise par MTR). */
    public static final String TAG = "lapapeterie_straight";

    private StraightRail() {
    }

    public static boolean isStraight(Rail rail) {
        return rail.getStyles().contains(TAG);
    }

    /** Implemente par {@code RailMath} via mixin. */
    public interface Straightenable {
        void lapapeterie$straighten(Position start, Position end, double verticalRadius);
    }

    /** Angle de la ligne start -> end, dans la convention de MTR (atan2(z, x) en degres). */
    public static float lineAngleDegrees(long dx, long dz) {
        return (float) Math.toDegrees(Math.atan2(dz, dx));
    }
}
