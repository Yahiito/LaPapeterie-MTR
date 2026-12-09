package fr.lapapeterie.mtr;

import fr.lapapeterie.mtr.block.ModBlocks;
import fr.lapapeterie.mtr.item.FastRailConnector;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.mtr.mapping.holder.ItemSettings;

import java.util.ArrayList;
import java.util.List;

@Mod(LaPapeterieMTR.MOD_ID)
public final class LaPapeterieMTR {
    public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("lapapeterie_mtr");

    public static final String MOD_ID = "lapapeterie_mtr";

    /** Vitesses des connecteurs ajoutes (MTR s'arrete a 300 km/h avec le rail diamant). */
    public static final int[] SPEEDS = {350, 400, 500, 600, 800, 1000};

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final List<RegistryObject<Item>> RAIL_CONNECTORS = new ArrayList<>();

    static {
        for (int speed : SPEEDS) {
            RAIL_CONNECTORS.add(ITEMS.register("rail_connector_" + speed,
                    () -> new FastRailConnector(speed, false, new ItemSettings(new Item.Properties()))));
            RAIL_CONNECTORS.add(ITEMS.register("rail_connector_" + speed + "_one_way",
                    () -> new FastRailConnector(speed, true, new ItemSettings(new Item.Properties()))));
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.lapapeterie_mtr"))
            .icon(() -> new ItemStack(RAIL_CONNECTORS.get(RAIL_CONNECTORS.size() - 2).get()))
            .displayItems((params, output) -> {
                RAIL_CONNECTORS.forEach(item -> output.accept(item.get()));
                ModBlocks.ALL.forEach(block -> output.accept(block.get()));
            })
            .build());

    public LaPapeterieMTR() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        fr.lapapeterie.mtr.station.StationContent.init();
        fr.lapapeterie.mtr.station.StationNetwork.register();
        ModBlocks.BLOCKS.register(modBus);
        fr.lapapeterie.mtr.station.StationContent.BLOCK_ENTITIES.register(modBus);
        fr.lapapeterie.mtr.station.StationContent.ENTITIES.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
