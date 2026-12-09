package fr.lapapeterie.mtr.deco;

import fr.lapapeterie.mtr.station.StationContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Texte d'un {@link LabelBlock} (vide = texte par defaut du bloc), synchronise vers les clients. */
public class LabelBlockEntity extends BlockEntity {
    private String text = "";

    public LabelBlockEntity(BlockPos pos, BlockState state) {
        super(StationContent.LABEL_BE.get(), pos, state);
    }

    public String getText() {
        if (!text.isEmpty()) return text;
        return getBlockState().getBlock() instanceof LabelBlock b ? b.defaultText : "";
    }

    public void setText(String value) {
        int max = getBlockState().getBlock() instanceof LabelBlock b ? b.maxLength : 16;
        value = value == null ? "" : value.strip();
        text = value.length() > max ? value.substring(0, max) : value;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("text", text);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        text = tag.getString("text");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Paquet client -> serveur : nouveau texte (verifie : joueur a moins de 8 blocs). */
    public record Edit(BlockPos pos, String text) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeUtf(text, 64);
        }

        public static Edit decode(FriendlyByteBuf buf) {
            return new Edit(buf.readBlockPos(), buf.readUtf(64));
        }

        public void handle(ServerPlayer player) {
            if (player == null || player.distanceToSqr(pos.getCenter()) > 64) return;
            if (player.level().getBlockEntity(pos) instanceof LabelBlockEntity be) be.setText(text);
        }
    }
}
