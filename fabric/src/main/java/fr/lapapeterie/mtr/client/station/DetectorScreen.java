package fr.lapapeterie.mtr.client.station;

import fr.lapapeterie.mtr.station.DetectorBlockEntity;
import fr.lapapeterie.mtr.station.Jingles;
import fr.lapapeterie.mtr.station.StationNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.mtr.core.data.Station;
import org.mtr.mod.client.MinecraftClientData;

import java.util.ArrayList;
import java.util.List;

/** Reglage du detecteur (clic droit avec le Pinceau MTR) : phrase, jingle, gare de diffusion. */
public class DetectorScreen extends Screen {
    private final BlockPos pos;
    private EditBox message;
    private int jingle;
    private final List<String> stations = new ArrayList<>();
    private int station;
    private final List<String> voices = new ArrayList<>(Announcer.voices());
    private int voice;

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new DetectorScreen(pos));
    }

    private DetectorScreen(BlockPos pos) {
        super(Component.literal("Annonce de gare"));
        this.pos = pos;
        stations.add("");
        for (Object o : MinecraftClientData.getInstance().stations) {
            String name = StationData.firstLanguage(((Station) o).getName());
            if (!name.isEmpty() && !stations.contains(name)) stations.add(name);
        }
        stations.subList(1, stations.size()).sort(String.CASE_INSENSITIVE_ORDER);
    }

    private String stationLabel() {
        String s = stations.get(station);
        return "Gare : " + (s.isEmpty() ? "celle du détecteur" : s);
    }

    /** fr_FR-siwis-medium -> "Voix : siwis (Piper)". */
    private String voiceLabel() {
        String v = voices.get(voice);
        String[] parts = v.split("-");
        return "Voix : " + (parts.length >= 2 ? parts[1] : v) + " (Piper)";
    }

    @Override
    protected void init() {
        String text = DetectorBlockEntity.DEFAULT_MESSAGE;
        jingle = 1;
        if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof DetectorBlockEntity be) {
            text = be.getMessage();
            jingle = be.getJingle();
            int i = stations.indexOf(be.getStation());
            if (i < 0) {
                stations.add(be.getStation());
                i = stations.size() - 1;
            }
            station = i;
            voice = Math.max(0, voices.indexOf(be.getVoice()));
        }
        if (voices.isEmpty()) voices.add("fr_FR-siwis-medium");
        int x = width / 2 - 160, y = height / 2 - 50;
        message = new EditBox(font, x, y, 320, 20, Component.literal("Phrase"));
        message.setMaxLength(300);
        message.setValue(text);
        addRenderableWidget(message);
        addRenderableWidget(Button.builder(Component.literal("Jingle : " + Jingles.NAMES[jingle]), b -> {
            jingle = (jingle + 1) % Jingles.NAMES.length;
            b.setMessage(Component.literal("Jingle : " + Jingles.NAMES[jingle]));
            Announcer.preview(jingle);
        }).bounds(x, y + 30, 155, 20).build());
        addRenderableWidget(Button.builder(Component.literal(stationLabel()), b -> {
            station = (station + 1) % stations.size();
            b.setMessage(Component.literal(stationLabel()));
        }).bounds(x + 165, y + 30, 155, 20).build());
        addRenderableWidget(Button.builder(Component.literal(voiceLabel()), b -> {
            voice = (voice + 1) % voices.size();
            b.setMessage(Component.literal(voiceLabel()));
        }).bounds(x, y + 54, 210, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Écouter"), b ->
                Announcer.say(message.getValue(), jingle, "", voices.get(voice), null)).bounds(x + 220, y + 54, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Enregistrer"), b -> {
            fr.lapapeterie.mtr.client.StationClient.config(new StationNetwork.Config(pos, message.getValue(), jingle, stations.get(station), voices.get(voice)));
            onClose();
        }).bounds(x, y + 84, 155, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> onClose()).bounds(x + 165, y + 84, 155, 20).build());
        setInitialFocus(message);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 80, 0xFFFFFF);
        g.drawString(font, "Phrase annoncée quand un train passe sur le détecteur :", width / 2 - 160, height / 2 - 62, 0xA0A0A0);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
