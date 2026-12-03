package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Sert uniquement de support au rendu de l'ecran (aucune donnee : tout vient de MTR). */
public class BoardBlockEntity extends BlockEntity {
    public BoardBlockEntity(BlockPos pos, BlockState state) {
        super(StationContent.BOARD_BE.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(2);
    }
}
