package fr.lapapeterie.mtr.station;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Reglages du detecteur d'annonces (phrase, jingle, gare de diffusion), sauvegardes et synchronises aux clients. */
public class DetectorBlockEntity extends BlockEntity {
    public static final String DEFAULT_MESSAGE = "Le train va entrer en gare. Éloignez-vous de la bordure du quai, s'il vous plaît.";
    private String message = DEFAULT_MESSAGE;
    private int jingle = 1;
    private String station = "";
    private String voice = "fr_FR-siwis-medium";
    /** Cote serveur : derniere annonce (anti-repetition pendant le passage du train). */
    public long lastAnnounce;

    public DetectorBlockEntity(BlockPos pos, BlockState state) {
        super(StationContent.DETECTOR_BE.get(), pos, state);
    }

    public String getMessage() {
        return message;
    }

    public int getJingle() {
        return jingle;
    }

    /** Nom de la gare MTR ou diffuser ("" = la gare ou se trouve le detecteur). */
    public String getStation() {
        return station;
    }

    /** Modele Piper (dossier voices de ColonyLife). */
    public String getVoice() {
        return voice;
    }

    public void setConfig(String message, int jingle, String station, String voice) {
        this.voice = voice.replaceAll("[^A-Za-z0-9_\\-]", "");
        this.message = message.length() > 300 ? message.substring(0, 300) : message;
        this.jingle = Math.max(0, Math.min(Jingles.COUNT, jingle));
        this.station = station.length() > 100 ? station.substring(0, 100) : station;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("message", message);
        tag.putInt("jingle", jingle);
        tag.putString("station", station);
        tag.putString("voice", voice);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("message")) message = tag.getString("message");
        if (tag.contains("jingle")) jingle = tag.getInt("jingle");
        station = tag.getString("station");
        if (tag.contains("voice")) voice = tag.getString("voice");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
