package fr.lapapeterie.mtr.deco;

import fr.lapapeterie.mtr.block.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bloc portant une inscription modifiable (lettre de voie, numero de comptoir, porte d'embarquement, sortie).
 * Clic droit avec le Pinceau MTR : saisie du texte. Le texte est dessine par {@code LabelRenderer}.
 */
public class LabelBlock extends StationBlock implements EntityBlock {
    public enum Kind { VOIE, PORTE, COMPTOIR, SORTIE }

    public final Kind kind;
    public final String defaultText;
    public final int maxLength;

    public LabelBlock(Properties properties, VoxelShape northShape, Kind kind, String defaultText, int maxLength) {
        super(properties, northShape, true);
        this.kind = kind;
        this.defaultText = defaultText;
        this.maxLength = maxLength;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(org.mtr.mod.Items.BRUSH.get().data)) return InteractionResult.PASS;
        if (level.isClientSide && level.getBlockEntity(pos) instanceof LabelBlockEntity be) {
            DecoPlatform.client(() -> () -> fr.lapapeterie.mtr.client.deco.LabelScreen.open(pos, be.getText(), maxLength));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LabelBlockEntity(pos, state);
    }
}
