package fr.lapapeterie.mtr.block;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Blocs de gare : quais, bande d'eveil, mobilier, panneaux. */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LaPapeterieMTR.MOD_ID);
    public static final List<RegistryObject<? extends Block>> ALL = new ArrayList<>();

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 6f).sound(SoundType.METAL).noOcclusion();
    }

    private static double p(double v) {
        return v / 16;
    }

    public static final RegistryObject<Block> QUAI_BETON = register("quai_beton", () -> new Quai(stone()));
    public static final RegistryObject<Block> QUAI_BORDURE = register("quai_bordure",
            () -> new QuaiBordure(stone(), Shapes.block(), false));
    public static final RegistryObject<Block> BANDE_EVEIL = register("bande_eveil",
            () -> new QuaiBande(stone().noOcclusion(), Shapes.box(0, 0, 0, 1, p(1), 1)));
    public static final RegistryObject<Block> BANC_QUAI = register("banc_quai",
            () -> new fr.lapapeterie.mtr.deco.SeatBlock(metal(), Shapes.or(Shapes.box(0, 0, p(3), 1, p(8.5), p(13)),
                    Shapes.box(0, p(8.5), p(11.5), 1, p(15), p(13.5))), p(8.5)));
    public static final RegistryObject<Block> POUBELLE_QUAI = register("poubelle_quai",
            () -> new ShapedBlock(metal(), Shapes.box(p(4), 0, p(4), p(12), p(13), p(12))));
    public static final RegistryObject<Block> COMPOSTEUR = register("composteur",
            () -> new StationBlock(metal(), Shapes.box(p(4.5), 0, p(5), p(11.5), p(18), p(11)), true));
    public static final RegistryObject<Block> PANNEAU_QUAI = register("panneau_quai",
            () -> new fr.lapapeterie.mtr.deco.LabelBlock(metal(), Shapes.box(p(2), 0, p(7), p(14), p(22), p(9)),
                    fr.lapapeterie.mtr.deco.LabelBlock.Kind.VOIE, "A", 3));
    public static final RegistryObject<Block> PANNEAU_SORTIE = register("panneau_sortie",
            () -> new fr.lapapeterie.mtr.deco.LabelBlock(metal(), Shapes.box(p(1), p(2), p(7), p(15), 1, p(9)),
                    fr.lapapeterie.mtr.deco.LabelBlock.Kind.SORTIE, "SORTIE", 12));
    public static final RegistryObject<Block> HORLOGE_QUAI = register("horloge_quai",
            () -> new fr.lapapeterie.mtr.deco.ClockBlock(metal(), Shapes.box(p(3), p(1), p(7), p(13), 1, p(9))));

    // ---- Gare : marquage, garde-corps, barriere, distributeur, pilier, abri
    public static final RegistryObject<Block> QUAI_MARQUAGE = register("quai_marquage",
            () -> new QuaiBordure(stone(), Shapes.block(), false));
    public static final RegistryObject<Block> GARDE_CORPS = register("garde_corps",
            () -> new StationBlock(metal(), Shapes.box(0, 0, p(6.5), 1, 1.5, p(9.5)), true));
    public static final RegistryObject<Block> BARRIERE_QUAI = register("barriere_quai",
            () -> new StationBlock(metal(), Shapes.box(0, 0, p(7), 1, 1.5, p(9)), true));
    public static final RegistryObject<Block> DISTRIBUTEUR = register("distributeur",
            () -> new StationBlock(metal(), Shapes.box(p(1.5), 0, p(3), p(14.5), p(24), p(12.5)), true));
    public static final RegistryObject<Block> PILIER = register("pilier",
            () -> new ShapedBlock(stone().noOcclusion(), Shapes.box(p(4), 0, p(4), p(12), 1, p(12))));
    public static final RegistryObject<Block> ABRI_QUAI = register("abri_quai",
            () -> new StationBlock(metal(), Shapes.or(Shapes.box(0, 0, p(13), 1, 1, p(14)),
                    Shapes.box(0, p(15), p(2), 1, 1, 1)), true));

    // ---- Aeroport : comptoir, sieges, potelet, tapis a bagages, panneau de porte, carrelage
    public static final RegistryObject<Block> COMPTOIR_ENREGISTREMENT = register("comptoir_enregistrement",
            () -> new fr.lapapeterie.mtr.deco.LabelBlock(metal(), Shapes.box(0, 0, p(5), 1, p(15), 1),
                    fr.lapapeterie.mtr.deco.LabelBlock.Kind.COMPTOIR, "12", 3));
    public static final RegistryObject<Block> SIEGES_ATTENTE = register("sieges_attente",
            () -> new fr.lapapeterie.mtr.deco.SeatBlock(metal(), Shapes.or(Shapes.box(0, 0, p(3), 1, p(6), p(11)),
                    Shapes.box(0, p(6), p(10), 1, p(14), p(11))), p(6)));
    public static final RegistryObject<Block> POTELET = register("potelet",
            () -> new StationBlock(metal(), Shapes.or(Shapes.box(p(7), 0, p(7), p(9), 1.5, p(9)),
                    Shapes.box(0, p(11.5), p(7.5), 1, 1.5, p(8.5))), true));
    public static final RegistryObject<Block> TAPIS_BAGAGES = register("tapis_bagages",
            () -> new fr.lapapeterie.mtr.deco.ConveyorBlock(metal()));
    public static final RegistryObject<Block> PANNEAU_PORTE = register("panneau_porte",
            () -> new fr.lapapeterie.mtr.deco.LabelBlock(metal(), Shapes.box(p(2), p(2), p(7), p(14), 1, p(9)),
                    fr.lapapeterie.mtr.deco.LabelBlock.Kind.PORTE, "A12", 5));
    public static final RegistryObject<Block> CARRELAGE_AEROPORT = register("carrelage_aeroport", () -> new Block(stone()));

    /** Blocs dont le modele a des pixels transparents (coins arrondis, cadran rond). */
    public static List<RegistryObject<? extends Block>> cutout() {
        return List.of(PANNEAU_QUAI, PANNEAU_SORTIE, HORLOGE_QUAI, PANNEAU_PORTE);
    }

    // PlatformHelper : MTR ouvre les portes des trains a cote de ces blocs (comme ses propres quais).
    static class Quai extends Block implements org.mtr.mod.block.PlatformHelper {
        Quai(Properties p) { super(p); }
    }

    static class QuaiBordure extends StationBlock implements org.mtr.mod.block.PlatformHelper {
        QuaiBordure(Properties p, net.minecraft.world.phys.shapes.VoxelShape s, boolean f) { super(p, s, f); }
    }

    static class QuaiBande extends ShapedBlock implements org.mtr.mod.block.PlatformHelper {
        QuaiBande(Properties p, net.minecraft.world.phys.shapes.VoxelShape s) { super(p, s); }
    }

    private ModBlocks() {
    }

    public static <T extends Block> RegistryObject<T> register(String name, Supplier<T> block) {
        RegistryObject<T> object = BLOCKS.register(name, block);
        LaPapeterieMTR.ITEMS.register(name, () -> new BlockItem(object.get(), new Item.Properties()));
        ALL.add(object);
        return object;
    }
}
