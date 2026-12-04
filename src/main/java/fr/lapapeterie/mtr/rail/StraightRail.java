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

    /** Rails par paire de noeuds : les trajets des trains (PathData) reprennent le trace reel au lieu d'un rail MTR par defaut. */
    public static final java.util.Map<String, Rail> RAILS = new java.util.concurrent.ConcurrentHashMap<>();

    public static String key(Position a, Position b) {
        final String sa = a.getX() + "," + a.getY() + "," + a.getZ();
        final String sb = b.getX() + "," + b.getY() + "," + b.getZ();
        return sa.compareTo(sb) < 0 ? sa + "|" + sb : sb + "|" + sa;
    }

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

        /** Remet le trace calcule par MTR. */
        void lapapeterie$restore();

        boolean lapapeterie$isCustom();
    }

    // ------------------------------------------------------------------ inclinaison N:1
    /** Marqueur d inclinaison : "lapapeterie_slope_N" = N blocs en avant pour 1 sur le cote (0 = dans l axe). */
    public static final String SLOPE_PREFIX = "lapapeterie_slope_";
    public static final String SLOPE_OFF = "lapapeterie_slope_off";
    /** Choix proposes dans le menu du Pinceau (-1 = libre, comme MTR). */
    public static final int[] SLOPES = {-1, 0, 1, 2, 3, 4, 5, 6, 8, 10, 12, 16};

    /** Inclinaison du rail, ou -1. */
    public static int slopeOf(Rail rail) {
        for (String style : rail.getStyles()) {
            if (style.startsWith(SLOPE_PREFIX) && !style.equals(SLOPE_OFF)) {
                try {
                    return Integer.parseInt(style.substring(SLOPE_PREFIX.length()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return -1;
    }

    public static String slopeLabel(int n) {
        return n < 0 ? "Libre" : n == 0 ? "Axe (0°)" : n + ":1";
    }

    /** Direction N:1 (parmi les 8 possibles) la plus proche du vecteur donne, en vecteur unitaire. */
    public static double[] slopeDirection(int n, double towardX, double towardZ) {
        double[][] candidates = n == 0
                ? new double[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}
                : new double[][]{{n, 1}, {n, -1}, {-n, 1}, {-n, -1}, {1, n}, {1, -n}, {-1, n}, {-1, -n}};
        double[] best = null;
        double bestDot = -Double.MAX_VALUE;
        for (double[] c : candidates) {
            double[] u = normalize(c[0], c[1]);
            double dot = u[0] * towardX + u[1] * towardZ;
            if (dot > bestDot) {
                bestDot = dot;
                best = u;
            }
        }
        return best;
    }

    /**
     * Direction imposee par un rail incline colle au noeud, orientee pour entrer dans le rail courant
     * (dont la corde part du noeud vers {@code intoX, intoZ}), ou null si aucun voisin incline.
     */
    public static double[] slopedNeighbourDirection(Iterable<Rail> neighbours, double intoX, double intoZ) {
        for (Rail neighbour : neighbours) {
            int n = slopeOf(neighbour);
            if (n < 0) {
                continue;
            }
            RailAccess access = (RailAccess) (Object) neighbour;
            Position p1 = access.lapapeterie$position1();
            Position p2 = access.lapapeterie$position2();
            double[] d = slopeDirection(n, p2.getX() - p1.getX(), p2.getZ() - p1.getZ());
            if (d == null) {
                continue;
            }
            return d[0] * intoX + d[1] * intoZ >= 0 ? d : new double[]{-d[0], -d[1]};
        }
        return null;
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
