package fr.lapapeterie.mtr.station;

import fr.lapapeterie.mtr.LaPapeterieMTR;
import fr.lapapeterie.mtr.block.ModBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Ecrans d'information voyageurs et detecteur d'annonces. */
public final class StationContent {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, LaPapeterieMTR.MOD_ID);

    private static BlockBehaviour.Properties screen() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5f, 6f)
                .sound(SoundType.METAL).noOcclusion().lightLevel(s -> 6);
    }

    public static final RegistryObject<Block> ECRAN_DEPARTS = ModBlocks.register("ecran_departs", () -> new BoardBlock(screen(), false));
    public static final RegistryObject<Block> ECRAN_ARRIVEES = ModBlocks.register("ecran_arrivees", () -> new BoardBlock(screen(), true));
    public static final RegistryObject<Block> ECRAN_VOLS_DEPARTS = ModBlocks.register("ecran_vols_departs", () -> new BoardBlock(screen(), false, 1));
    public static final RegistryObject<Block> ECRAN_VOLS_ARRIVEES = ModBlocks.register("ecran_vols_arrivees", () -> new BoardBlock(screen(), true, 1));
    public static final RegistryObject<Block> ECRAN_PORTE = ModBlocks.register("ecran_porte", () -> new BoardBlock(screen(), false, 2));
    public static final RegistryObject<Block> DETECTEUR_TRAIN = ModBlocks.register("detecteur_train",
            () -> new DetectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 6f).sound(SoundType.METAL)));

    public static final RegistryObject<Block> HAUT_PARLEUR = ModBlocks.register("haut_parleur",
            () -> new SpeakerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 6f).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<BlockEntityType<SpeakerBlockEntity>> SPEAKER_BE = BLOCK_ENTITIES.register("haut_parleur",
            () -> BlockEntityType.Builder.of(SpeakerBlockEntity::new, HAUT_PARLEUR.get()).build(null));
    public static final RegistryObject<BlockEntityType<BoardBlockEntity>> BOARD_BE = BLOCK_ENTITIES.register("ecran",
            () -> BlockEntityType.Builder.of(BoardBlockEntity::new, ECRAN_DEPARTS.get(), ECRAN_ARRIVEES.get(),
                    ECRAN_VOLS_DEPARTS.get(), ECRAN_VOLS_ARRIVEES.get(), ECRAN_PORTE.get()).build(null));
    public static final RegistryObject<BlockEntityType<DetectorBlockEntity>> DETECTOR_BE = BLOCK_ENTITIES.register("detecteur_train",
            () -> BlockEntityType.Builder.of(DetectorBlockEntity::new, DETECTEUR_TRAIN.get()).build(null));

    // ---- blocs de decor : inscriptions modifiables, horloge, sieges
    public static final RegistryObject<BlockEntityType<fr.lapapeterie.mtr.deco.LabelBlockEntity>> LABEL_BE = BLOCK_ENTITIES.register("inscription",
            () -> BlockEntityType.Builder.of(fr.lapapeterie.mtr.deco.LabelBlockEntity::new, ModBlocks.PANNEAU_QUAI.get(),
                    ModBlocks.PANNEAU_SORTIE.get(), ModBlocks.PANNEAU_PORTE.get(), ModBlocks.COMPTOIR_ENREGISTREMENT.get()).build(null));
    public static final RegistryObject<BlockEntityType<fr.lapapeterie.mtr.deco.ClockBlock.Holder>> CLOCK_BE = BLOCK_ENTITIES.register("horloge",
            () -> BlockEntityType.Builder.of(fr.lapapeterie.mtr.deco.ClockBlock.Holder::new, ModBlocks.HORLOGE_QUAI.get()).build(null));
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, LaPapeterieMTR.MOD_ID);
    public static final RegistryObject<net.minecraft.world.entity.EntityType<fr.lapapeterie.mtr.deco.SeatEntity>> SEAT = ENTITIES.register("siege",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.lapapeterie.mtr.deco.SeatEntity>of(fr.lapapeterie.mtr.deco.SeatEntity::new,
                    net.minecraft.world.entity.MobCategory.MISC).sized(0.01f, 0.01f).noSummon().clientTrackingRange(8).build("siege"));

    public static void init() {
    }

    private StationContent() {
    }
}
