package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Tient a jour, cote client, la liste des haut-parleurs charges (pour savoir d'ou sortent les annonces). */
public class SpeakerBlockEntity extends BlockEntity {
    public static final Set<BlockPos> CLIENT_SPEAKERS = ConcurrentHashMap.newKeySet();

    public SpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(StationContent.SPEAKER_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide) CLIENT_SPEAKERS.add(worldPosition.immutable());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide) CLIENT_SPEAKERS.remove(worldPosition);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null && level.isClientSide) CLIENT_SPEAKERS.remove(worldPosition);
    }
}
