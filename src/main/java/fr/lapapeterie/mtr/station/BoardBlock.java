package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Ecran d'affichage des trains facon gare francaise (Departs en bleu, Arrivees en vert).
 * Les horaires viennent du serveur MTR (memes donnees pour tous les joueurs) ; clic droit = ecran detaille.
 */
public class BoardBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public final boolean arrivals;
    /** 0 = gare, 1 = aeroport (vols), 2 = porte d'embarquement. */
    public final int kind;
    private static final VoxelShape[] SHAPES = {
            Shapes.box(0, 0, 14 / 16d, 1, 1, 1),   // nord : colle au mur sud, face vers le nord
            Shapes.box(0, 0, 0, 2 / 16d, 1, 1),    // est
            Shapes.box(0, 0, 0, 1, 1, 2 / 16d),    // sud
            Shapes.box(14 / 16d, 0, 0, 1, 1, 1),   // ouest
    };

    public BoardBlock(Properties properties, boolean arrivals) {
        this(properties, arrivals, 0);
    }

    public BoardBlock(Properties properties, boolean arrivals, int kind) {
        super(properties);
        this.arrivals = arrivals;
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPES[1];
            case SOUTH -> SHAPES[2];
            case WEST -> SHAPES[3];
            default -> SHAPES[0];
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoardBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> fr.lapapeterie.mtr.client.station.BoardScreen.open(pos, arrivals, kind));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
