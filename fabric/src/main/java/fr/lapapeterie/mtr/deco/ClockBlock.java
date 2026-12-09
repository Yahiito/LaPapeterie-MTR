package fr.lapapeterie.mtr.deco;

import fr.lapapeterie.mtr.block.StationBlock;
import fr.lapapeterie.mtr.station.StationContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Horloge de quai : les aiguilles (heures, minutes) suivent l'heure du monde Minecraft. */
public class ClockBlock extends StationBlock implements EntityBlock {
    public ClockBlock(Properties properties, VoxelShape northShape) {
        super(properties, northShape, true);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Holder(pos, state);
    }

    /** Support du rendu des aiguilles (aucune donnee). */
    public static class Holder extends BlockEntity {
        public Holder(BlockPos pos, BlockState state) {
            super(StationContent.CLOCK_BE.get(), pos, state);
        }
    }
}
