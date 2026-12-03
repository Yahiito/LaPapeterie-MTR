package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Support du tick client du detecteur. */
public class DetectorBlockEntity extends BlockEntity {
    public DetectorBlockEntity(BlockPos pos, BlockState state) {
        super(StationContent.DETECTOR_BE.get(), pos, state);
    }
}
