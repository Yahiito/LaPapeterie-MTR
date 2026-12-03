package fr.lapapeterie.mtr.rail;

import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.tool.Vector;

/**
 * Rails "tout droit" (bouton du Pinceau MTR).
 * <p>
 * MTR ne connait que 16 directions de noeud (tous les 22,5 degres) : un rail entre deux noeuds decales devient
 * une courbe en S. Un rail marque avec {@link #TAG} dans ses styles est trace en ligne droite parfaite entre ses
 * deux noeuds. Si un autre rail est colle a l'un des bouts, le rail part dans son prolongement et rejoint la ligne
 * en douceur (courbe de Bezier tangente aux deux bouts), pour ne pas faire d'angle avec la voie voisine.
 */
public final class StraightRail {

    /** Marqueur stocke dans la liste des styles du rail (sauvegarde et synchronise par MTR). */
    public static final String TAG = "lapapeterie_straight";

    private StraightRail() {
    }

    public static boolean isStraight(Rail rail) {
        return rail.getStyles().contains(TAG);
    }

    /** Implemente par {@code RailMath} via mixin. Tangentes : NaN = suivre la ligne droite. */
    public interface PathTarget {
        void lapapeterie$setPath(Position start, Position end, double tanStartX, double tanStartZ,
                                 double tanEndX, double tanEndZ, double verticalRadius);
    }

    /** Implemente par {@code Rail} via mixin. */
    public interface RailAccess {
        Position lapapeterie$position1();

        Position lapapeterie$position2();
    }

    /**
     * Direction dans laquelle un train sort du rail voisin {@code neighbour} en arrivant au noeud {@code node}
     * (vecteur unitaire {x, z}), ou null si inconnue.
     */
    public static double[] exitDirection(Rail neighbour, Position node) {
        RailAccess access = (RailAccess) (Object) neighbour;
        Position p1 = access.lapapeterie$position1();
        Position p2 = access.lapapeterie$position2();
        Position other = p1.equals(node) ? p2 : p1;
        if (isStraight(neighbour)) {
            // Un autre rail "tout droit" : on suit sa corde (pas de dependance circulaire entre rails droits).
            return normalize(node.getX() - other.getX(), node.getZ() - other.getZ());
        }
        double length = neighbour.railMath.getLength();
        if (length < 1.0E-3) {
            return null;
        }
        Vector a = neighbour.railMath.getPosition(0, false);
        boolean nodeAtStart = Math.abs(a.x() - (node.getX() + 0.5)) < 0.01 && Math.abs(a.z() - (node.getZ() + 0.5)) < 0.01;
        double step = Math.min(0.25, length);
        Vector atNode = neighbour.railMath.getPosition(nodeAtStart ? 0 : length, false);
        Vector inside = neighbour.railMath.getPosition(nodeAtStart ? step : length - step, false);
        return normalize(atNode.x() - inside.x(), atNode.z() - inside.z());
    }

    public static double[] normalize(double x, double z) {
        double l = Math.hypot(x, z);
        return l < 1.0E-9 ? null : new double[]{x / l, z / l};
    }
}
