package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Detecteur de train : a poser sous/au bord d'un quai MTR. Il suit les trains du quai le plus proche (5 blocs)
 * et declenche les annonces sonores ("va entrer en gare", "va partir"). Chaque joueur entend la meme annonce au
 * meme moment car tous lisent les horaires synchronises du serveur MTR.
 * Clic droit : change le type d'annonce (etat de bloc, synchronise).
 */
public class DetectorBlock extends Block implements EntityBlock {
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
    public static final String[] MODES = {"arrivée et départ", "arrivée seulement", "départ seulement"};

    public DetectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MODE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MODE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            int mode = (state.getValue(MODE) + 1) % 3;
            level.setBlock(pos, state.setValue(MODE, mode), 3);
            player.displayClientMessage(Component.literal("Annonces : " + MODES[mode]), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DetectorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide || type != StationContent.DETECTOR_BE.get()) return null;
        return (l, p, s, be) -> fr.lapapeterie.mtr.client.station.DetectorClient.tick(l, p, s);
    }
}
