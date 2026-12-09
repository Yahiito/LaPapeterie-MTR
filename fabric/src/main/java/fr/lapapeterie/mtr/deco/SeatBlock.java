package fr.lapapeterie.mtr.deco;

import fr.lapapeterie.mtr.block.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Banc ou rangee de sieges : clic droit main vide pour s'asseoir (accroupi pour se lever). */
public class SeatBlock extends StationBlock {
    /** Hauteur de l'assise, en blocs. */
    public final double seatHeight;

    public SeatBlock(Properties properties, VoxelShape northShape, double seatHeight) {
        super(properties, northShape, true);
        this.seatHeight = seatHeight;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty() || player.isPassenger()) return InteractionResult.PASS;
        if (!level.isClientSide && !SeatEntity.sit(level, pos, player, seatHeight)) return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
