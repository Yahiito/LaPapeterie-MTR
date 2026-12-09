package fr.lapapeterie.mtr.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tapis a bagages : se raccorde a ses voisins dans les 4 directions (lignes droites, angles, T, croix).
 * Les rebords ne sont dessines que du cote sans voisin.
 */
public class ConveyorBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.box(0, 0, 0, 1, 7.5 / 16, 1);
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    public ConveyorBlock(Properties properties) {
        super(properties);
        BlockState s = stateDefinition.any();
        for (Direction d : SIDES) s = s.setValue(prop(d), false);
        registerDefaultState(s);
    }

    private static BooleanProperty prop(Direction d) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(d);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction d : SIDES) builder.add(prop(d));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = defaultBlockState();
        for (Direction d : SIDES) s = s.setValue(prop(d), context.getLevel().getBlockState(context.getClickedPos().relative(d)).getBlock() instanceof ConveyorBlock);
        return s;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (dir.getAxis().isVertical()) return state;
        return state.setValue(prop(dir), neighbor.getBlock() instanceof ConveyorBlock);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
