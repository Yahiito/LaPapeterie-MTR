package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Haut-parleur de gare (au plafond) : diffuse les annonces des detecteurs de la meme gare MTR. */
public class SpeakerBlock extends fr.lapapeterie.mtr.block.StationBlock implements EntityBlock {
    public SpeakerBlock(Properties properties) {
        super(properties, Shapes.box(4 / 16d, 6 / 16d, 4 / 16d, 12 / 16d, 1, 12 / 16d), true);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpeakerBlockEntity(pos, state);
    }
}
