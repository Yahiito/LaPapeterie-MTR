package fr.lapapeterie.mtr.station;

/** Jingles originaux joues avant les annonces (0 = aucun). Notes en Hz, duree d'une note en secondes. */
public final class Jingles {
    public static final String[] NAMES = {"Aucun", "Carillon", "Ding-dong", "Trois tons", "Arpège doux"};
    public static final int COUNT = NAMES.length - 1;
    public static final double[][] NOTES = {
            {},
            {523.25, 659.25, 783.99, 1046.5},
            {659.25, 523.25},
            {783.99, 659.25, 523.25},
            {440.0, 554.37, 659.25, 880.0, 659.25},
    };
    public static final double[] NOTE_LENGTH = {0, 0.32, 0.6, 0.4, 0.22};

    private Jingles() {
    }
}
